package org.nem.deploy;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import org.eclipse.jetty.server.Server;
import org.hamcrest.MatcherAssert;
import org.hamcrest.core.*;
import org.junit.jupiter.api.*;
import org.mockito.Mockito;

public class CommonStarterTest {

	// region stopServerAsync

	@Test
	public void stopServerAsyncDoesNotImmediatelyStopServer() {
		// Arrange:
		final CommonStarter starter = Mockito.spy(new CommonStarter());

		// Act:
		final CompletableFuture<?> future = starter.stopServerAsync();

		// Assert:
		MatcherAssert.assertThat(future.isDone(), IsEqual.equalTo(false));

		// Cleanup:
		future.join();
	}

	@Test
	public void stopServerAsyncDelegatesToStopServer() {
		// Arrange:
		final CommonStarter starter = Mockito.spy(new CommonStarter());

		// Act:
		final CompletableFuture<Boolean> future = starter.stopServerAsync();
		final boolean result = future.join();

		// Assert:
		MatcherAssert.assertThat(result, IsEqual.equalTo(true));
		Mockito.verify(starter, Mockito.times(1)).stopServer();
	}

	@Test
	public void stopServerAsyncFutureIsCompletedOnFailure() {
		// Arrange:
		final CommonStarter starter = Mockito.spy(new CommonStarter());
		Mockito.doThrow(new RuntimeException()).when(starter).stopServer();

		// Act:
		final CompletableFuture<Boolean> future = starter.stopServerAsync();
		final boolean result = future.join();

		// Assert:
		MatcherAssert.assertThat(result, IsEqual.equalTo(false));
		Mockito.verify(starter, Mockito.times(1)).stopServer();
	}

	// endregion

	// region stopServersOnShutdown

	@Test
	public void stopServersOnShutdownStopsServersAndReportsCleanStop() throws Exception {
		// Arrange:
		final CommonStarter starter = new CommonStarter();
		final Server server = new Server(0);
		starter.start(server);
		final ByteArrayOutputStream output = new ByteArrayOutputStream();

		// Act:
		starter.stopServersOnShutdown(new PrintStream(output, true, StandardCharsets.UTF_8));

		// Assert:
		MatcherAssert.assertThat(server.isStopped(), IsEqual.equalTo(true));
		MatcherAssert.assertThat(output.toString(StandardCharsets.UTF_8),
				IsEqual.equalTo(String.format("NIS %s stopped cleanly%n", CommonStarter.META_DATA.getVersion())));
	}

	@Test
	public void stopServersOnShutdownReportsFailedStop() throws Exception {
		// Arrange:
		final CommonStarter starter = new CommonStarter();
		final Server server = Mockito.mock(Server.class);
		Mockito.doThrow(new IllegalStateException("badness")).when(server).stop();
		starter.start(server);
		final ByteArrayOutputStream output = new ByteArrayOutputStream();

		// Act:
		starter.stopServersOnShutdown(new PrintStream(output, true, StandardCharsets.UTF_8));

		// Assert:
		final String text = output.toString(StandardCharsets.UTF_8);
		MatcherAssert.assertThat(text, StringContains.containsString("failed to stop cleanly"));
		MatcherAssert.assertThat(text, StringContains.containsString("badness"));
	}

	@Test
	public void stopServersOnShutdownStopsRemainingServersWhenOneFailsToStop() throws Exception {
		// Arrange:
		final CommonStarter starter = new CommonStarter();
		final Server failingServer = Mockito.mock(Server.class);
		Mockito.doThrow(new IllegalStateException("badness")).when(failingServer).stop();
		final Server server = new Server(0);
		starter.start(failingServer);
		starter.start(server);
		final ByteArrayOutputStream output = new ByteArrayOutputStream();

		// Act:
		starter.stopServersOnShutdown(new PrintStream(output, true, StandardCharsets.UTF_8));

		// Assert:
		MatcherAssert.assertThat(server.isStopped(), IsEqual.equalTo(true));
		MatcherAssert.assertThat(output.toString(StandardCharsets.UTF_8), StringContains.containsString("failed to stop cleanly"));
	}

	@Test
	public void stopServersOnShutdownReportsFailedStartWhenBootFails() {
		// Arrange: the deploy module has no org.nem.specific.deploy.appconfig package, so boot cannot find a configuration policy
		final CommonStarter starter = new CommonStarter();
		starter.bootAndWait(new String[0]);
		final ByteArrayOutputStream output = new ByteArrayOutputStream();

		// Act:
		starter.stopServersOnShutdown(new PrintStream(output, true, StandardCharsets.UTF_8));

		// Assert:
		MatcherAssert.assertThat(output.toString(StandardCharsets.UTF_8),
				IsEqual.equalTo(String.format("NIS %s failed to start%n", CommonStarter.META_DATA.getVersion())));
	}

	@Test
	public void stopServersOnShutdownReportsFailedStartWhenBootThrowsError() {
		// Arrange:
		final CommonStarter starter = new CommonStarter() {
			@Override
			void boot(final String[] args) {
				throw new NoClassDefFoundError("badness");
			}
		};
		starter.bootAndWait(new String[0]);
		final ByteArrayOutputStream output = new ByteArrayOutputStream();

		// Act:
		starter.stopServersOnShutdown(new PrintStream(output, true, StandardCharsets.UTF_8));

		// Assert:
		MatcherAssert.assertThat(output.toString(StandardCharsets.UTF_8),
				IsEqual.equalTo(String.format("NIS %s failed to start%n", CommonStarter.META_DATA.getVersion())));
	}

	@Test
	public void stopServersOnShutdownStopsServerThatIsStarting() throws Exception {
		// Arrange: shutdown begins while the server is starting
		final CommonStarter starter = new CommonStarter();
		final Server server = Mockito.mock(Server.class);
		Mockito.doAnswer(invocation -> {
			starter.stopServersOnShutdown(new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8));
			return null;
		}).when(server).start();

		// Act:
		starter.start(server);

		// Assert:
		Mockito.verify(server, Mockito.times(1)).stop();
	}

	@Test
	public void startDoesNotStartServerAfterShutdownBegins() throws Exception {
		// Arrange:
		final CommonStarter starter = new CommonStarter();
		starter.stopServersOnShutdown(new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8));
		final Server server = Mockito.mock(Server.class);

		// Act:
		final IllegalStateException ex = Assertions.assertThrows(IllegalStateException.class, () -> starter.start(server));

		// Assert:
		MatcherAssert.assertThat(ex.getMessage(), IsEqual.equalTo("shutdown has begun"));
		Mockito.verify(server, Mockito.never()).start();
	}

	// endregion
}
