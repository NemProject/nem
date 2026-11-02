package org.nem.deploy.server;

import jakarta.websocket.server.ServerContainer;
import java.net.URI;
import java.net.http.*;
import java.util.concurrent.*;
import org.eclipse.jetty.ee11.servlet.ServletContextHandler;
import org.eclipse.jetty.server.*;
import org.hamcrest.MatcherAssert;
import org.hamcrest.core.*;
import org.junit.jupiter.api.*;
import org.mockito.Mockito;
import org.nem.deploy.*;
import org.springframework.context.annotation.*;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.*;

public class NemWebsockServerBootstrapperTest {
	private static final String CROSS_ORIGIN = "http://wallet.example";

	private Server server;
	private int port;

	@BeforeEach
	public void startServer() throws Exception {
		final CommonConfiguration configuration = Mockito.mock(CommonConfiguration.class);
		Mockito.when(configuration.getMaxThreads()).thenReturn(50);
		Mockito.when(configuration.getWebsocketPort()).thenReturn(0);
		Mockito.when(configuration.useDosFilter()).thenReturn(true);
		final NemConfigurationPolicy policy = Mockito.mock(NemConfigurationPolicy.class);
		Mockito.doReturn(TestWebsocketConfig.class).when(policy).getWebAppWebsockInitializerClass();

		final AnnotationConfigApplicationContext appCtx = new AnnotationConfigApplicationContext();
		appCtx.refresh();
		this.server = new NemWebsockServerBootstrapper(appCtx, configuration, policy).boot();
		this.server.start();
		this.port = ((ServerConnector) this.server.getConnectors()[0]).getLocalPort();
	}

	@AfterEach
	public void stopServer() throws Exception {
		this.server.stop();
	}

	@Test
	public void sockJsInfoAcceptsCrossOriginRequest() throws Exception {
		// Arrange:
		final HttpRequest request = HttpRequest.newBuilder(this.uri("http", "/w/messages/info")).header("Origin", CROSS_ORIGIN).build();

		// Act:
		final HttpResponse<String> response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());

		// Assert:
		MatcherAssert.assertThat(response.statusCode(), IsEqual.equalTo(200));
		MatcherAssert.assertThat(response.body(), StringContains.containsString("\"websocket\":true"));
	}

	@Test
	public void rawWebsocketAcceptsCrossOriginStompConnect() throws Exception {
		// Act:
		final String frame = this.connectAndReceive("/w/messages/websocket", "CONNECT\naccept-version:1.2\n\n\0");

		// Assert:
		MatcherAssert.assertThat(frame, StringStartsWith.startsWith("CONNECTED\n"));
	}

	@Test
	public void sockJsWebsocketTransportAcceptsCrossOriginConnection() throws Exception {
		// Act:
		final String frame = this.connectAndReceive("/w/messages/000/session/websocket", null);

		// Assert: "o" is the SockJS open frame
		MatcherAssert.assertThat(frame, IsEqual.equalTo("o"));
	}

	@Test
	public void sessionIdleTimeoutOutlastsBlockInterval() {
		// Arrange:
		final ServletContextHandler context = this.server.getDescendant(ServletContextHandler.class);
		final ServerContainer container = (ServerContainer) context.getServletContext().getAttribute(ServerContainer.class.getName());

		// Assert: blocks arrive about every 60 seconds and STOMP clients may not send heart-beats
		MatcherAssert.assertThat(container.getDefaultMaxSessionIdleTimeout(), IsEqual.equalTo(300000L));
	}

	private URI uri(final String scheme, final String path) {
		return URI.create(String.format("%s://127.0.0.1:%d%s", scheme, this.port, path));
	}

	private String connectAndReceive(final String path, final String message) throws Exception {
		final CompletableFuture<String> frame = new CompletableFuture<>();
		final WebSocket webSocket = HttpClient.newHttpClient().newWebSocketBuilder().header("Origin", CROSS_ORIGIN)
				.buildAsync(this.uri("ws", path), new WebSocket.Listener() {
					private final StringBuilder builder = new StringBuilder();

					@Override
					public CompletionStage<?> onText(final WebSocket webSocket, final CharSequence data, final boolean last) {
						this.builder.append(data);
						if (last) {
							frame.complete(this.builder.toString());
						}

						webSocket.request(1);
						return null;
					}
				}).get(5, TimeUnit.SECONDS);
		try {
			if (null != message) {
				webSocket.sendText(message, true).get(5, TimeUnit.SECONDS);
			}

			return frame.get(5, TimeUnit.SECONDS);
		} finally {
			webSocket.abort();
		}
	}

	// region TestWebsocketConfig

	@Configuration
	@EnableWebSocketMessageBroker
	public static class TestWebsocketConfig implements WebSocketMessageBrokerConfigurer {
		@Override
		public void configureMessageBroker(final MessageBrokerRegistry registry) {
			registry.enableSimpleBroker("/blocks");
			registry.setApplicationDestinationPrefixes("/w/api");
		}

		@Override
		public void registerStompEndpoints(final StompEndpointRegistry registry) {
			registry.addEndpoint("/messages").setAllowedOriginPatterns("*").withSockJS();
		}
	}

	// endregion
}
