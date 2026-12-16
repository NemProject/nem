package org.nem.core.connect;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.*;
import com.github.tomakehurst.wiremock.matching.UrlPattern;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;
import java.util.function.*;
import org.apache.hc.client5.http.async.methods.*;
import org.hamcrest.MatcherAssert;
import org.hamcrest.core.*;
import org.junit.jupiter.api.*;
import org.mockito.Mockito;
import org.nem.core.serialization.Deserializer;
import org.nem.core.test.*;
import org.nem.core.utils.ExceptionUtils;

public class HttpMethodClientTest {
	private static final HttpDeserializerResponseStrategy DEFAULT_STRATEGY = new HttpJsonResponseStrategy(null);
	private static final int GOOD_TIMEOUT = 15000;

	private static <T> HttpMethodClient.AsyncToken<T> sendPost(final HttpMethodClient<T> client, final URL url,
			final HttpResponseStrategy<T> responseStrategy) {
		return client.post(url, new HttpJsonPostRequest(new MockSerializableEntity()), responseStrategy);
	}

	@Nested
	public class GetMethodTest extends TestRunner {
		public GetMethodTest() {
			super("GET", HttpMethodClient::get);
		}
	}

	@Nested
	public class PostMethodTest extends TestRunner {
		public PostMethodTest() {
			super("POST", HttpMethodClientTest::sendPost);
		}

		@Test
		public void sendPostsPayloadWithContentType() {
			this.runTestJsonWithMockService((mockService, requestUrl) -> {
				// Arrange:
				final HttpMethodClient<Deserializer> client = createClient(GOOD_TIMEOUT);
				final HttpJsonPostRequest request = new HttpJsonPostRequest(new MockSerializableEntity());

				// Act:
				client.post(this.stringToUrl(requestUrl), request, DEFAULT_STRATEGY).get();

				// Assert:
				mockService.verify(WireMock.postRequestedFor(WireMock.urlEqualTo(URI.create(requestUrl).getPath()))
						.withHeader("Content-Type", WireMock.equalTo("application/json"))
						.withRequestBody(WireMock.binaryEqualTo(request.getPayload())));
			});
		}
	}

	@Test
	public void abortClosesReusedConnectionWhileResponseIsStreaming() throws Exception {
		try (final ServerSocket serverSocket = new ServerSocket(0, 50, InetAddress.getLoopbackAddress())) {
			// Arrange: the server answers /fast, then streams the /slow body one byte at a time on the same connection
			final CountDownLatch streaming = new CountDownLatch(1);
			final CompletableFuture<Void> connectionClosed = new CompletableFuture<>();
			final Thread server = new Thread(() -> serveFastThenStreamSlowly(serverSocket, streaming, connectionClosed));
			server.setDaemon(true);
			server.start();

			final String baseUrl = String.format("http://127.0.0.1:%d", serverSocket.getLocalPort());
			final HttpMethodClient<Object> client = createClient(GOOD_TIMEOUT);
			final MockHttpResponseStrategy<Object> strategy = new MockHttpResponseStrategy<>();

			// - the first request leaves an idle kept-alive connection in the pool, which the second request reuses
			client.get(URI.create(baseUrl + "/fast").toURL(), strategy).get();
			final HttpMethodClient.AsyncToken<Object> token = client.get(URI.create(baseUrl + "/slow").toURL(), strategy);
			MatcherAssert.assertThat(streaming.await(5, TimeUnit.SECONDS), IsEqual.equalTo(true));

			// Act:
			token.abort();

			// Assert: the connection is closed instead of staying leased while the peer keeps streaming
			connectionClosed.get(5, TimeUnit.SECONDS);
			client.close();
		}
	}

	private static void serveFastThenStreamSlowly(final ServerSocket serverSocket, final CountDownLatch streaming,
			final CompletableFuture<Void> connectionClosed) {
		try (final Socket socket = serverSocket.accept()) {
			final InputStream in = new BufferedInputStream(socket.getInputStream());
			final OutputStream out = socket.getOutputStream();
			readRequestHead(in);
			out.write("HTTP/1.1 200 OK\r\nContent-Length: 2\r\n\r\nok".getBytes(StandardCharsets.US_ASCII));
			out.flush();

			readRequestHead(in);
			out.write("HTTP/1.1 200 OK\r\nContent-Length: 1000000\r\n\r\n".getBytes(StandardCharsets.US_ASCII));
			out.flush();
			streaming.countDown();
			for (int i = 0; i < 200; ++i) {
				out.write('x');
				out.flush();
				Thread.sleep(100);
			}
		} catch (final IOException e) {
			// writing fails once the client has closed the connection
			connectionClosed.complete(null);
		} catch (final InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}

	private static void readRequestHead(final InputStream in) throws IOException {
		int matched = 0;
		while (matched < 4) {
			final int c = in.read();
			if (-1 == c) {
				throw new EOFException();
			}

			matched = c == "\r\n\r\n".charAt(matched) ? matched + 1 : ('\r' == c ? 1 : 0);
		}
	}

	private static <T> HttpMethodClient<T> createClient(final int timeout) {
		return new HttpMethodClient<>(timeout, timeout, 10000);
	}

	private static class TestRunner {
		private static final int LOCAL_TEST_SERVER_PORT = 8890;

		private static final String TEST_JSON_ENDPOINT_URI = "/test.json";
		private static final String GOOD_URL = String.format("http://localhost:%d%s", LOCAL_TEST_SERVER_PORT, TEST_JSON_ENDPOINT_URI);

		private static final String TIMEOUT_ENDPOINT_URI = "/timeout";
		private static final String TIMEOUT_URL = String.format("http://localhost:%d%s", LOCAL_TEST_SERVER_PORT, TIMEOUT_ENDPOINT_URI);

		private static final String MALFORMED_URI = "http://www.example.com/customers/[12345]";
		private static final String HOST_LESS_URI = "file:///~/calendar";

		public interface SendAsyncStrategy {
			<T> HttpMethodClient.AsyncToken<T> send(final HttpMethodClient<T> client, final URL url,
					final HttpResponseStrategy<T> responseStrategy);
		}

		private final String httpMethod;
		private final SendAsyncStrategy strategy;

		public TestRunner(final String httpMethod, final SendAsyncStrategy strategy) {
			this.httpMethod = httpMethod;
			this.strategy = strategy;
		}

		@Test
		public void cannotCallSendAfterClose() {
			this.runTestJsonWithMockService((mockService, requestUrl) -> {
				// Arrange:
				final HttpMethodClient<Deserializer> client = createClient(GOOD_TIMEOUT);

				// Act:
				client.close();

				// Assert: this should fail because the underlying client is closed
				ExceptionAssert.assertThrows(v -> this.strategy.send(client, this.stringToUrl(requestUrl), DEFAULT_STRATEGY).get(),
						FatalPeerException.class);
			});
		}

		@Test
		public void sendReturnsJsonDeserializerOnSuccess() {
			this.runTestJsonWithMockService((mockService, requestUrl) -> {
				// Arrange:
				final HttpMethodClient<Deserializer> client = createClient(GOOD_TIMEOUT);

				// Act:
				final Deserializer deserializer = this.strategy.send(client, this.stringToUrl(requestUrl), DEFAULT_STRATEGY).get();

				// Assert:
				MatcherAssert.assertThat(deserializer, IsNull.notNullValue());
				MatcherAssert.assertThat(deserializer.readString("test"), IsEqual.equalTo("org.nem.core.connect.HttpMethodClientTest"));
				MatcherAssert.assertThat(deserializer.readString("one"), IsEqual.equalTo("two"));
			});

		}

		@Test
		public void sendDelegatesToStrategyOnSuccess() {
			this.runTestJsonWithMockService((mockService, requestUrl) -> {
				// Arrange:
				final HttpDeserializerResponseStrategy strategy = Mockito.mock(HttpDeserializerResponseStrategy.class);
				final HttpMethodClient<Deserializer> client = createClient(GOOD_TIMEOUT);

				// Act:
				this.strategy.send(client, this.stringToUrl(requestUrl), strategy).get();

				// Assert:
				Mockito.verify(strategy, Mockito.times(1)).coerce(Mockito.any(SimpleHttpRequest.class),
						Mockito.any(SimpleHttpResponse.class));
			});
		}

		@Test
		public void sendSetsRequestHeadersCorrectly() {
			this.runTestJsonWithMockService((mockService, requestUrl) -> {
				// Arrange:
				final MockHttpResponseStrategy<Object> strategy = new MockHttpResponseStrategy<>();
				final HttpMethodClient<Object> client = new HttpMethodClient<>(GOOD_TIMEOUT, GOOD_TIMEOUT, GOOD_TIMEOUT);

				// Act:
				this.strategy.send(client, this.stringToUrl(requestUrl), strategy).get();

				// Assert:
				MatcherAssert.assertThat(strategy.getRequestMethod(), IsEqual.equalTo(this.httpMethod));
				MatcherAssert.assertThat(strategy.getRequestContentType(), IsEqual.equalTo("application/json"));
				MatcherAssert.assertThat(strategy.getRequestAcceptHeader(), IsEqual.equalTo("content-type/supported"));
			});
		}

		@Test
		public void sendThrowsInactivePeerExceptionOnConnectionTimeout() {
			Assertions.assertThrows(InactivePeerException.class, () -> {
				this.runTestWithTimeoutService((mockService, requestUrl) -> {
					// Arrange:
					// - stop the service so that it's no longer running and will reject connections
					mockService.stop();
					final HttpMethodClient<Deserializer> client = new HttpMethodClient<>(500, GOOD_TIMEOUT, GOOD_TIMEOUT);

					// Act:
					this.strategy.send(client, this.stringToUrl(requestUrl), DEFAULT_STRATEGY).get();
				});
			});
		}

		@Test
		public void sendDoesNotRequestCompressedResponses() {
			this.runTestJsonWithMockService((mockService, requestUrl) -> {
				// Arrange:
				final HttpMethodClient<Deserializer> client = createClient(GOOD_TIMEOUT);

				// Act:
				this.strategy.send(client, this.stringToUrl(requestUrl), DEFAULT_STRATEGY).get();

				// Assert: responses are buffered in memory, so a compressed response from a peer could inflate without bound
				mockService.verify(
						WireMock.anyRequestedFor(WireMock.urlEqualTo(URI.create(requestUrl).getPath())).withoutHeader("Accept-Encoding"));
			});
		}

		@Test
		public void sendDoesNotRetryWhenPeerAsksToRetryLater() {
			this.runTestWithMockService((mockService, requestUrl) -> {
				// Arrange:
				final HttpMethodClient<Deserializer> client = createClient(GOOD_TIMEOUT);

				// Act:
				Assertions.assertThrows(FatalPeerException.class,
						() -> this.strategy.send(client, this.stringToUrl(requestUrl), DEFAULT_STRATEGY).get());

				// Assert: a peer must not be able to make the client retry (or wait) via Retry-After
				mockService.verify(1, WireMock.anyRequestedFor(WireMock.urlEqualTo(TIMEOUT_ENDPOINT_URI)));
			}, new MappingBuilder[]{
					createRetryLaterStub(WireMock::get), createRetryLaterStub(WireMock::post)
			}, TIMEOUT_URL);
		}

		private static MappingBuilder createRetryLaterStub(final Function<UrlPattern, MappingBuilder> createBuilder) {
			return createBuilder.apply(WireMock.urlEqualTo(TIMEOUT_ENDPOINT_URI))
					.willReturn(WireMock.aResponse().withStatus(503).withHeader("Retry-After", "1"));
		}

		@Test
		public void sendThrowsInactivePeerExceptionOnConnectTimeout() {
			// Arrange: 10.255.255.1 is not routable, so the connection attempt times out
			final HttpMethodClient<Deserializer> client = new HttpMethodClient<>(500, GOOD_TIMEOUT, GOOD_TIMEOUT);

			// Act + Assert:
			Assertions.assertThrows(InactivePeerException.class,
					() -> this.strategy.send(client, this.stringToUrl("http://10.255.255.1"), DEFAULT_STRATEGY).get());
		}

		@Test
		public void sendThrowsBusyPeerExceptionOnSocketTimeout() {
			Assertions.assertThrows(BusyPeerException.class, () -> {
				this.runTestWithTimeoutService((mockService, requestUrl) -> {
					// Arrange:
					// - delay every response to simulate a socket timeout
					mockService.setGlobalFixedDelay(10000);
					final HttpMethodClient<Deserializer> client = new HttpMethodClient<>(GOOD_TIMEOUT, 500, GOOD_TIMEOUT);

					// Act:
					this.strategy.send(client, this.stringToUrl(requestUrl), DEFAULT_STRATEGY).get();
				});
			});
		}

		protected void runTestJsonWithMockService(final BiConsumer<WireMockServer, String> action) {
			this.runTestWithMockService(action, new MappingBuilder[]{
					createJsonTestEndpointStub(WireMock::get), createJsonTestEndpointStub(WireMock::post)
			}, GOOD_URL);
		}

		private void runTestWithTimeoutService(final BiConsumer<WireMockServer, String> action) {
			this.runTestWithMockService(action, new MappingBuilder[]{
					createTimeoutStub(WireMock::get), createTimeoutStub(WireMock::post)
			}, TIMEOUT_URL);
		}

		private void runTestWithMockService(final BiConsumer<WireMockServer, String> action, MappingBuilder[] stubbedEndpoints,
				String requestUrl) {
			WireMockServer mockService = null;
			try {
				mockService = new WireMockServer(LOCAL_TEST_SERVER_PORT);
				mockService.start();
				for (MappingBuilder endpoint : stubbedEndpoints) {
					mockService.stubFor(endpoint);
				}
				action.accept(mockService, requestUrl);
			} finally {
				if (null != mockService) {
					mockService.stop();
				}
			}
		}

		private static MappingBuilder createJsonTestEndpointStub(final Function<UrlPattern, MappingBuilder> createBuilder) {
			return createEndpointStub(createBuilder, TEST_JSON_ENDPOINT_URI,
					"{ \"test\": \"org.nem.core.connect" + ".HttpMethodClientTest\", \"one\": \"two\" }", 200);
		}

		private static MappingBuilder createTimeoutStub(final Function<UrlPattern, MappingBuilder> createBuilder) {
			return createEndpointStub(createBuilder, TIMEOUT_ENDPOINT_URI, null, 200);
		}

		private static MappingBuilder createEndpointStub(final Function<UrlPattern, MappingBuilder> createBuilder, String uri, String body,
				int status) {
			ResponseDefinitionBuilder responseDefinitionBuilder = WireMock.aResponse().withHeader("content-type", "application/json")
					.withStatus(status);
			if (body != null) {
				responseDefinitionBuilder = responseDefinitionBuilder.withBody(body);
			}
			return createBuilder.apply(WireMock.urlEqualTo(uri)).willReturn(responseDefinitionBuilder);
		}

		@Test
		public void sendThrowsCancellationExceptionOnCancel() {
			Assertions.assertThrows(CancellationException.class, () -> {
				this.runTestJsonWithMockService((mockService, requestUrl) -> {
					// Arrange:
					final HttpMethodClient<Deserializer> client = createClient(1);

					// Act:
					final HttpMethodClient.AsyncToken<Deserializer> token = this.strategy.send(client, this.stringToUrl(requestUrl),
							DEFAULT_STRATEGY);
					token.abort();
					token.get();
				});
			});
		}

		@Test
		@SuppressWarnings("deprecation") // only the java.net.URL ctor (deprecated in JDK 20) can build a url that URI cannot parse
		public void sendThrowsFatalPeerExceptionOnUriError() throws MalformedURLException {
			Assertions.assertThrows(FatalPeerException.class, () -> {
				// Arrange:
				final HttpMethodClient<Deserializer> client = createClient(GOOD_TIMEOUT);
				final URL url = new URL(MALFORMED_URI);

				// Act:
				this.strategy.send(client, url, DEFAULT_STRATEGY).get();
			});
		}

		@Test
		public void sendThrowsFatalPeerExceptionOnClientProtocolError() {
			Assertions.assertThrows(FatalPeerException.class, () -> {
				// Arrange:
				final HttpMethodClient<Deserializer> client = createClient(GOOD_TIMEOUT);

				// Act:
				this.strategy.send(client, this.stringToUrl(HOST_LESS_URI), DEFAULT_STRATEGY).get();
			});
		}

		@Test
		public void sendFailsFutureWithFatalPeerExceptionOnInvalidPort() {
			// Arrange: a peer can advertise any port
			final HttpMethodClient<Deserializer> client = createClient(GOOD_TIMEOUT);

			// Act: send must not throw, so callers looping over peers still contact the others
			final HttpMethodClient.AsyncToken<Deserializer> token = this.strategy.send(client, this.stringToUrl("http://localhost:70000/"),
					DEFAULT_STRATEGY);

			// Assert:
			final ExecutionException ex = Assertions.assertThrows(ExecutionException.class, () -> token.getFuture().get());
			MatcherAssert.assertThat(ex.getCause(), IsInstanceOf.instanceOf(FatalPeerException.class));
		}

		@Test
		public void sendIsCancelledIfOperationTakesTooLong() {
			Assertions.assertThrows(CancellationException.class, () -> {
				// Arrange:
				final HttpMethodClient<Deserializer> client = new HttpMethodClient<>(100 * GOOD_TIMEOUT, 100 * GOOD_TIMEOUT,
						GOOD_TIMEOUT / 20);

				// Act:
				this.strategy.send(client, this.stringToUrl("http://10.255.255.1"), DEFAULT_STRATEGY).get();
			});
		}

		protected URL stringToUrl(final String s) {
			return ExceptionUtils.propagate(() -> URI.create(s).toURL());
		}
	}

	private static class MockHttpResponseStrategy<T> implements HttpResponseStrategy<T> {
		private String requestMethod;
		private String requestContentType;
		private String requestAcceptHeader;

		@Override
		public T coerce(final SimpleHttpRequest request, final SimpleHttpResponse response) {
			this.requestMethod = request.getMethod();
			this.requestContentType = null == response.getContentType() ? null : response.getContentType().getMimeType();
			this.requestAcceptHeader = request.getFirstHeader("Accept").getValue();
			return null;
		}

		@Override
		public String getSupportedContentType() {
			return "content-type/supported";
		}

		public String getRequestMethod() {
			return this.requestMethod;
		}

		public String getRequestContentType() {
			return this.requestContentType;
		}

		public String getRequestAcceptHeader() {
			return this.requestAcceptHeader;
		}
	}
}
