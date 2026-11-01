package org.nem.deploy.server;

import jakarta.servlet.ServletContextListener;
import java.util.Objects;
import org.eclipse.jetty.ee11.servlet.ServletContextHandler;
import org.eclipse.jetty.http.*;
import org.eclipse.jetty.server.*;
import org.eclipse.jetty.util.*;
import org.eclipse.jetty.util.thread.*;
import org.nem.deploy.*;
import org.springframework.web.context.ContextLoaderListener;

/**
 * Abstract class for booting a server.
 */
public abstract class AbstractServerBootstrapper {
	private static final int IDLE_TIMEOUT = 30000;

	private final CommonConfiguration configuration;

	/**
	 * Creates a bootstrapper.
	 *
	 * @param configuration The configuration.
	 */
	protected AbstractServerBootstrapper(final CommonConfiguration configuration) {
		this.configuration = configuration;
	}

	/**
	 * Gets the configuration.
	 *
	 * @return The configuration.
	 */
	protected CommonConfiguration getConfiguration() {
		return this.configuration;
	}

	/**
	 * Boots the server.
	 *
	 * @return The server.
	 */
	public Server boot() {
		final Server server = this.createServer();

		final ServerConnector connector = this.createConnector(server);
		connector.setIdleTimeout(IDLE_TIMEOUT);

		// let empty segments (repeated slashes) through to CompactPathHandler instead of answering 400
		connector.getConnectionFactory(HttpConnectionFactory.class).getHttpConfiguration()
				.setUriCompliance(UriCompliance.DEFAULT.with("NIS", UriCompliance.Violation.AMBIGUOUS_EMPTY_SEGMENT));
		server.addConnector(connector);

		server.setHandler(new CompactPathHandler(this.createHandlers()));
		server.setDumpAfterStart(false);
		server.setDumpBeforeStop(false);
		return server;
	}

	private Server createServer() {
		// Taken from Jetty doc
		final QueuedThreadPool threadPool = new QueuedThreadPool();
		threadPool.setMaxThreads(this.configuration.getMaxThreads());
		final Server server = new Server(threadPool);
		return server;
	}

	private Handler createHandlers() {
		final ServletContextHandler servletContext = new ServletContextHandler();

		// Special Listener to set-up the environment for Spring
		servletContext.addEventListener(this.getCustomServletListener());
		servletContext.addEventListener(new ContextLoaderListener());
		servletContext.setErrorHandler(new JsonErrorHandler(CommonStarter.TIME_PROVIDER));
		this.configureContext(servletContext);

		return servletContext;
	}

	/**
	 * Collapses repeated slashes in the request path (e.g. //chain/height), which NIS 0.6.102 (Jetty 9.4, Spring 5) answered, but Jetty 12
	 * rejects as an ambiguous URI and Spring 7 does not match.
	 */
	private static class CompactPathHandler extends Handler.Wrapper {
		public CompactPathHandler(final Handler handler) {
			super(handler);
		}

		@Override
		public boolean handle(final Request request, final Response response, final Callback callback) throws Exception {
			final String path = request.getHttpURI().getPath();
			final String compactPath = URIUtil.compactPath(path);
			final Request compactRequest = Objects.equals(path, compactPath)
					? request
					: Request.serveAs(request, HttpURI.build(request.getHttpURI()).path(compactPath));
			return super.handle(compactRequest, response, callback);
		}
	}

	/**
	 * Allows the derived class to customize the servlet context handler before the server starts.
	 *
	 * @param servletContext The servlet context handler.
	 */
	protected void configureContext(final ServletContextHandler servletContext) {
	}

	/**
	 * Creates a server connector.
	 *
	 * @param server The server.
	 * @return The server connector.
	 */
	protected abstract ServerConnector createConnector(final Server server);

	/**
	 * Gets the (optional) custom servlet listener.
	 *
	 * @return The custom servlet listener.
	 */
	protected abstract ServletContextListener getCustomServletListener();
}
