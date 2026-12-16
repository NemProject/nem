package org.nem.core.connect;

import java.io.*;
import java.net.*;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.concurrent.*;
import java.util.function.Function;
import java.util.logging.Logger;
import org.apache.hc.client5.http.ConnectTimeoutException;
import org.apache.hc.client5.http.async.methods.*;
import org.apache.hc.client5.http.config.*;
import org.apache.hc.client5.http.impl.async.*;
import org.apache.hc.client5.http.impl.nio.PoolingAsyncClientConnectionManagerBuilder;
import org.apache.hc.core5.concurrent.FutureCallback;
import org.apache.hc.core5.http.*;
import org.apache.hc.core5.http.ContentType;
import org.apache.hc.core5.http.nio.*;
import org.apache.hc.core5.http.protocol.HttpContext;
import org.apache.hc.core5.util.Timeout;
import org.nem.core.async.SleepFuture;
import org.nem.core.utils.ExceptionUtils;

/**
 * Helper class that wraps an HttpClient.
 *
 * @param <T> The type of responses.
 */
public class HttpMethodClient<T> implements Closeable {
	private static final Logger LOGGER = Logger.getLogger(HttpMethodClient.class.getName());

	private static final int MAX_CONNECTIONS = 100;
	private static final int MAX_CONNECTIONS_PER_ROUTE = 20;

	private final CloseableHttpAsyncClient httpClient;
	private final int requestTimeout;

	/**
	 * Creates a new HTTP method client with default timeouts.
	 */
	public HttpMethodClient() {
		this(5000, 10000, 3 * 60000);
	}

	/**
	 * Creates a new HTTP method client.
	 *
	 * @param connectionTimeout The connection timeout (in milliseconds) that should be used.
	 * @param socketTimeout The socket timeout (in milliseconds) that should be used.
	 * @param requestTimeout The request timeout (in milliseconds) that should be used.
	 */
	public HttpMethodClient(final int connectionTimeout, final int socketTimeout, final int requestTimeout) {
		final ConnectionConfig connectionConfig = ConnectionConfig.custom().setConnectTimeout(Timeout.ofMilliseconds(connectionTimeout))
				.setSocketTimeout(Timeout.ofMilliseconds(socketTimeout)).build();
		final RequestConfig requestConfig = RequestConfig.custom().setConnectionRequestTimeout(Timeout.ofMilliseconds(connectionTimeout))
				.setRedirectsEnabled(false).build();

		// keep HttpClient 4's behaviour: responses are buffered in memory, so never ask peers for compressed responses (a small gzip
		// body can inflate without bound), and never retry, so a peer cannot trigger retries or delays via Retry-After
		this.httpClient = HttpAsyncClients.custom().setDefaultRequestConfig(requestConfig).disableContentCompression()
				.disableAutomaticRetries()
				.setConnectionManager(PoolingAsyncClientConnectionManagerBuilder.create().setDefaultConnectionConfig(connectionConfig)
						.setMaxConnPerRoute(MAX_CONNECTIONS_PER_ROUTE).setMaxConnTotal(MAX_CONNECTIONS).build())
				.build();
		this.httpClient.start();

		this.requestTimeout = requestTimeout;
	}

	/**
	 * Issues a HTTP GET request.
	 *
	 * @param url The url.
	 * @param responseStrategy The response strategy.
	 * @return The response from the server.
	 */
	public AsyncToken<T> get(final URL url, final HttpResponseStrategy<T> responseStrategy) {
		return this.sendRequest(url, uri -> SimpleRequestBuilder.get(uri).build(), responseStrategy);
	}

	/**
	 * Issues a HTTP POST request.
	 *
	 * @param url The url.
	 * @param request The request.
	 * @param responseStrategy The response strategy.
	 * @return The response from the server.
	 */
	public AsyncToken<T> post(final URL url, final HttpPostRequest request, final HttpResponseStrategy<T> responseStrategy) {
		return this.sendRequest(url, uri -> createPostRequest(uri, request), responseStrategy);
	}

	private static SimpleHttpRequest createPostRequest(final URI uri, final HttpPostRequest request) {
		return SimpleRequestBuilder.post(uri).setBody(request.getPayload(), ContentType.create(request.getContentType())).build();
	}

	/**
	 * Sends an HTTP request.
	 *
	 * @param requestFactory The factory that creates the specified request.
	 * @param responseStrategy The response strategy.
	 * @return The response from the server.
	 */
	private AsyncToken<T> sendRequest(final URL url, final Function<URI, SimpleHttpRequest> requestFactory,
			final HttpResponseStrategy<T> responseStrategy) {
		try {
			final URI uri = url.toURI();

			final HttpMethodClientFutureCallback callback = new HttpMethodClientFutureCallback();
			final SimpleHttpRequest request;
			try {
				request = requestFactory.apply(uri);
			} catch (final IllegalArgumentException e) {
				// HttpClient 5 rejects an out-of-range port when building the request; fail only this request, as HttpClient 4 did,
				// so callers looping over peers still contact the others
				final FatalPeerException ex = new FatalPeerException(e);
				return new AsyncToken<>(() -> {
				}, CompletableFuture.failedFuture(ex));
			}

			request.setHeader("Accept", responseStrategy.getSupportedContentType());

			final AbortableResponseConsumer responseConsumer = new AbortableResponseConsumer();
			final Future<SimpleHttpResponse> requestFuture = this.httpClient.execute(SimpleRequestProducer.create(request),
					responseConsumer, callback);

			final CompletableFuture<T> responseFuture = callback.getFuture()
					.thenApply(response -> responseStrategy.coerce(request, response));

			// cancelling the future only stops a request that has not got a connection yet; on a reused connection the exchange
			// keeps the connection leased while the peer streams, so also make the consumer fail, which closes the connection
			final Runnable abort = () -> {
				responseConsumer.abort();
				requestFuture.cancel(true);
			};

			SleepFuture.create(this.requestTimeout).thenAccept(v -> {
				if (responseFuture.isDone()) {
					return;
				}

				LOGGER.warning(String.format("forcibly aborting request to %s", url));
				abort.run();
			});

			return new AsyncToken<>(abort, responseFuture);
		} catch (final URISyntaxException e) {
			throw new FatalPeerException(e);
		}
	}

	@Override
	public void close() {
		ExceptionUtils.propagateVoid(this.httpClient::close);
	}

	/**
	 * The result of an HttpMethodClient operation. This type exposes a future for chaining async operations as well as a method for
	 * aborting the operation.
	 *
	 * @param <T> The type of result.
	 */
	public static class AsyncToken<T> {

		private final Runnable abort;
		private final CompletableFuture<T> future;

		private AsyncToken(final Runnable abort, final CompletableFuture<T> future) {
			this.abort = abort;
			this.future = future;
		}

		/**
		 * Gets the future for the HTTP operation.
		 *
		 * @return The future.
		 */
		public CompletableFuture<T> getFuture() {
			return this.future;
		}

		/**
		 * Waits if necessary for the underlying future to complete, and then returns its result.
		 *
		 * @return The result value.
		 */
		public T get() {
			return ExceptionUtils.propagate(() -> this.getFuture().get());
		}

		/**
		 * Aborts the HTTP operation.
		 */
		public void abort() {
			this.abort.run();
		}
	}

	/**
	 * Buffers the response like SimpleResponseConsumer, but fails once aborted, so the connection is closed instead of returned to the pool
	 * while the peer is still sending the response.
	 */
	private static class AbortableResponseConsumer implements AsyncResponseConsumer<SimpleHttpResponse> {
		private final AsyncResponseConsumer<SimpleHttpResponse> consumer = SimpleResponseConsumer.create();
		private volatile boolean aborted;

		public void abort() {
			this.aborted = true;
		}

		private void checkNotAborted() throws IOException {
			if (this.aborted) {
				throw new IOException("request aborted");
			}
		}

		@Override
		public void consumeResponse(final HttpResponse response, final EntityDetails entityDetails, final HttpContext context,
				final FutureCallback<SimpleHttpResponse> resultCallback) throws HttpException, IOException {
			this.checkNotAborted();
			this.consumer.consumeResponse(response, entityDetails, context, resultCallback);
		}

		@Override
		public void informationResponse(final HttpResponse response, final HttpContext context) throws HttpException, IOException {
			this.consumer.informationResponse(response, context);
		}

		@Override
		public void updateCapacity(final CapacityChannel capacityChannel) throws IOException {
			this.consumer.updateCapacity(capacityChannel);
		}

		@Override
		public void consume(final ByteBuffer src) throws IOException {
			this.checkNotAborted();
			this.consumer.consume(src);
		}

		@Override
		public void streamEnd(final List<? extends Header> trailers) throws HttpException, IOException {
			this.consumer.streamEnd(trailers);
		}

		@Override
		public void failed(final Exception cause) {
			this.consumer.failed(cause);
		}

		@Override
		public void releaseResources() {
			this.consumer.releaseResources();
		}
	}

	private static class HttpMethodClientFutureCallback implements FutureCallback<SimpleHttpResponse> {

		private final CompletableFuture<SimpleHttpResponse> future = new CompletableFuture<>();

		public CompletableFuture<SimpleHttpResponse> getFuture() {
			return this.future;
		}

		@Override
		public void completed(final SimpleHttpResponse httpResponse) {
			this.future.complete(httpResponse);
		}

		@Override
		public void failed(final Exception e) {
			this.future.completeExceptionally(wrapException(e));
		}

		private static Exception wrapException(final Exception e) {
			// HttpClient 4 reported refused connections and connect timeouts as a plain ConnectException; HttpClient 5 reports them as
			// HttpHostConnectException (a ConnectException) and ConnectTimeoutException (a SocketTimeoutException), so check it first
			if (e instanceof ConnectException || e instanceof ConnectTimeoutException) {
				return new InactivePeerException(e);
			} else if (e instanceof SocketTimeoutException) {
				return new BusyPeerException(e);
			} else {
				return new FatalPeerException(e);
			}
		}

		@Override
		public void cancelled() {
			this.future.cancel(true);
		}
	}
}
