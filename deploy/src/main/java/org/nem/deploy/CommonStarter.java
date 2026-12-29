package org.nem.deploy;

import java.io.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.*;
import java.util.logging.*;
import org.eclipse.jetty.server.Server;
import org.nem.core.metadata.*;
import org.nem.core.time.*;
import org.nem.core.utils.*;
import org.nem.deploy.server.*;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

/**
 * Simple jetty bootstrapper using the Servlet API 3.x with programmatic configuration.
 */
public class CommonStarter {
	private static final Logger LOGGER = Logger.getLogger(CommonStarter.class.getName());

	/**
	 * The publicly available system time provider.
	 */
	public static final TimeProvider TIME_PROVIDER;

	/**
	 * The meta data (name, version,...) for this application.
	 */
	public static final ApplicationMetaData META_DATA;

	/**
	 * The common starter.
	 */
	public static final CommonStarter INSTANCE = new CommonStarter();

	private static final long ASYNC_SHUTDOWN_DELAY = 200;

	private static final Closeable FILE_LOCK_HANDLE;

	private static final String SERVER_NAME;

	private AnnotationConfigApplicationContext appCtx;
	private NemConfigurationPolicy configurationPolicy;

	// thread safe, because the shutdown hook can iterate it while the boot thread is still adding servers
	private final Collection<Server> servers = new CopyOnWriteArrayList<>();
	private volatile boolean bootFailed;

	// guarded by servers; once shutdown begins no server is started, so that the shutdown hook stops every server
	private boolean shuttingDown;

	static {
		// initialize logging before anything is logged; otherwise not all
		// settings will take effect
		final CommonConfiguration configuration = new CommonConfiguration();
		LoggingBootstrapper.bootstrap(configuration.getNemFolder());
		SERVER_NAME = configuration.getShortServerName().toUpperCase(Locale.ROOT);

		final File lockFile = Paths.get(configuration.getNemFolder(), configuration.getShortServerName().toLowerCase(Locale.ROOT) + ".lock")
				.toFile();
		FILE_LOCK_HANDLE = tryAcquireLock(lockFile);
		if (null == FILE_LOCK_HANDLE) {
			LOGGER.warning("Could not acquire exclusive lock to lock file");
		}

		// make sure to initialize these after bootstrapping logging as some of them write to the log
		TIME_PROVIDER = new SystemTimeProvider();
		META_DATA = MetaDataFactory.loadApplicationMetaData(CommonStarter.class, TIME_PROVIDER);
	}

	private static Closeable tryAcquireLock(final File lockFile) {
		LOGGER.info(String.format("Acquiring exclusive lock to lock file: %s", lockFile));
		return LockFile.tryAcquireLock(lockFile);
	}

	public static void main(final String[] args) {
		LOGGER.info("Starting embedded Jetty Server.");
		Runtime.getRuntime().addShutdownHook(new Thread(() -> INSTANCE.stopServersOnShutdown(System.err), "NemShutdownThread"));
		INSTANCE.bootAndWait(args);
		System.exit(1);
	}

	void bootAndWait(final String[] args) {
		try {
			this.boot(args);
			for (final Server server : this.servers) {
				server.join();
			}
		} catch (final InterruptedException e) {
			LOGGER.log(Level.INFO, "Received signal to shutdown.");
		} catch (final Throwable e) {
			// Throwable, so that an Error (e.g. NoClassDefFoundError from a bad jar) is also reported as a failed start
			this.bootFailed = true;
			LOGGER.log(Level.SEVERE, "Stopping Jetty Server.", e);
		} finally {
			// Last chance to save configuration
			LOGGER.info(String.format("%s %s shutdown...", META_DATA.getAppName(), META_DATA.getVersion()));
		}
	}

	private void initializeConfigurationPolicy() {
		this.appCtx = new AnnotationConfigApplicationContext("org.nem.specific.deploy.appconfig");
		this.configurationPolicy = this.appCtx.getBean(NemConfigurationPolicy.class);
	}

	/**
	 * Stops the server synchronously on the current thread.
	 */
	public void stopServer() {
		try {
			for (final Server server : this.servers) {
				server.stop();
			}
		} catch (final Exception e) {
			LOGGER.log(Level.SEVERE, "Can't stop server.", e);
		}
	}

	/**
	 * Stops the servers when the JVM shuts down. The outcome goes to the given stream (stderr) and not to the log, because
	 * java.util.logging closes its handlers in its own shutdown hook, which runs concurrently.
	 *
	 * @param stream The stream to report the outcome to.
	 */
	void stopServersOnShutdown(final PrintStream stream) {
		synchronized (this.servers) {
			this.shuttingDown = true;
		}

		final String name = String.format("%s %s", SERVER_NAME, META_DATA.getVersion());
		boolean stoppedCleanly = true;
		for (final Server server : this.servers) {
			try {
				server.stop();
			} catch (final Exception e) {
				stoppedCleanly = false;
				stream.println(String.format("%s failed to stop cleanly", name));
				e.printStackTrace(stream);
			}
		}

		if (this.bootFailed) {
			stream.println(String.format("%s failed to start", name));
		} else if (stoppedCleanly) {
			stream.println(String.format("%s stopped cleanly", name));
		}
	}

	/**
	 * Stops the server asynchronously on a different thread.
	 *
	 * @return A future that will evaluate to true on success and false on failure.
	 */
	public CompletableFuture<Boolean> stopServerAsync() {
		LOGGER.info(String.format("Async shut-down initiated in %d msec.", ASYNC_SHUTDOWN_DELAY));

		final CompletableFuture<Boolean> future = new CompletableFuture<>();
		final Thread thread = new Thread(() -> {
			try {
				ExceptionUtils.propagateVoid(() -> Thread.sleep(ASYNC_SHUTDOWN_DELAY));
				this.stopServer();
				future.complete(true);
			} finally {
				future.complete(false);
			}
		});
		thread.start();
		return future;
	}

	void boot(final String[] args) throws Exception {
		this.initializeConfigurationPolicy();

		final CommonConfiguration configuration = this.configurationPolicy.loadConfig(args);

		if (null != this.configurationPolicy.getWebAppWebsockInitializerClass()) {
			LOGGER.info("Calling websocket start().");
			final Server server = new NemWebsockServerBootstrapper(this.appCtx, configuration, this.configurationPolicy).boot();
			this.start(server);
		}

		if (null != this.configurationPolicy.getWebAppInitializerClass()) {
			LOGGER.info("Calling start().");
			final Server server = new NemServerBootstrapper(this.appCtx, configuration, this.configurationPolicy).boot();
			this.start(server);
		}
	}

	void start(final Server server) throws Exception {
		synchronized (this.servers) {
			if (this.shuttingDown) {
				throw new IllegalStateException("shutdown has begun");
			}

			// added before it starts, so that a shutdown during its start also stops it (Jetty's stop waits for the start)
			this.servers.add(server);
		}

		server.start();
		LOGGER.info(String.format("%s is ready to serve. URL is \"%s\".", CommonStarter.META_DATA.getAppName(), server.getURI()));
	}
}
