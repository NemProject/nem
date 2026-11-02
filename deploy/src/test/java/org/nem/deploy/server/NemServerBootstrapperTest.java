package org.nem.deploy.server;

import jakarta.servlet.http.HttpServletResponse;
import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.util.*;
import java.util.zip.GZIPOutputStream;
import net.minidev.json.*;
import org.eclipse.jetty.server.*;
import org.hamcrest.MatcherAssert;
import org.hamcrest.core.*;
import org.junit.jupiter.api.*;
import org.mockito.Mockito;
import org.nem.deploy.*;
import org.slf4j.LoggerFactory;
import org.slf4j.helpers.NOPLoggerFactory;
import org.springframework.context.annotation.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

public class NemServerBootstrapperTest {
	private Server server;
	private int port;

	@BeforeEach
	public void startServer() throws Exception {
		final CommonConfiguration configuration = Mockito.mock(CommonConfiguration.class);
		Mockito.when(configuration.getMaxThreads()).thenReturn(50);
		Mockito.when(configuration.getApiContext()).thenReturn("");
		Mockito.when(configuration.getHttpPort()).thenReturn(0);
		Mockito.when(configuration.useDosFilter()).thenReturn(true);
		final NemConfigurationPolicy policy = Mockito.mock(NemConfigurationPolicy.class);
		Mockito.doReturn(TestWebConfig.class).when(policy).getWebAppInitializerClass();

		final AnnotationConfigApplicationContext appCtx = new AnnotationConfigApplicationContext();
		appCtx.refresh();
		this.server = new NemServerBootstrapper(appCtx, configuration, policy).boot();
		this.server.start();
		this.port = ((ServerConnector) this.server.getConnectors()[0]).getLocalPort();
	}

	@AfterEach
	public void stopServer() throws Exception {
		this.server.stop();
	}

	// region successful responses

	@Test
	public void serverLeavesStoppingToCommonStarterShutdownHook() {
		// Assert: Jetty's own shutdown hook logs while java.util.logging closes its handlers
		MatcherAssert.assertThat(this.server.getStopAtShutdown(), IsEqual.equalTo(false));
	}

	@Test
	public void successfulResponseHasCorsHeaders() throws Exception {
		// Act:
		final HttpResponse<String> response = this.send("GET", "/ok", null);

		// Assert:
		MatcherAssert.assertThat(response.statusCode(), IsEqual.equalTo(200));
		MatcherAssert.assertThat(response.body(), IsEqual.equalTo("ok"));
		assertCorsHeaders(response);
	}

	@Test
	public void jsonResponseIsNotCompressedWhenClientAcceptsGzip() throws Exception {
		// Act: NIS 0.6.102 never compressed responses (its Jetty 9.4 GzipFilter was a no-op)
		final HttpResponse<String> response = this.sendWithAcceptEncoding("/json", "gzip");

		// Assert:
		MatcherAssert.assertThat(response.headers().firstValue("Content-Encoding").isPresent(), IsEqual.equalTo(false));
		MatcherAssert.assertThat(response.body(), IsEqual.equalTo(TestController.JSON));
	}

	@Test
	public void jsonResponseIsReturnedWhenClientRejectsIdentityEncoding() throws Exception {
		// Act:
		final HttpResponse<String> response = this.sendWithAcceptEncoding("/json", "identity;q=0");

		// Assert:
		MatcherAssert.assertThat(response.statusCode(), IsEqual.equalTo(200));
		MatcherAssert.assertThat(response.body(), IsEqual.equalTo(TestController.JSON));
	}

	@Test
	public void gzipRequestBodyIsNotDecompressed() throws Exception {
		// Arrange: inflating request bodies would let a small request exhaust the heap
		final ByteArrayOutputStream compressed = new ByteArrayOutputStream();
		try (GZIPOutputStream stream = new GZIPOutputStream(compressed)) {
			stream.write(new byte[10000]);
		}

		final HttpRequest request = HttpRequest.newBuilder(URI.create(String.format("http://127.0.0.1:%d/length", this.port)))
				.header("Content-Encoding", "gzip").POST(HttpRequest.BodyPublishers.ofByteArray(compressed.toByteArray())).build();

		// Act:
		final HttpResponse<String> response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());

		// Assert:
		MatcherAssert.assertThat(response.body(), IsEqual.equalTo(String.valueOf(compressed.size())));
	}

	@Test
	public void trailingSlashIsIgnored() throws Exception {
		// Act:
		final HttpResponse<String> response = this.send("GET", "/ok/", null);

		// Assert:
		MatcherAssert.assertThat(response.statusCode(), IsEqual.equalTo(200));
		MatcherAssert.assertThat(response.body(), IsEqual.equalTo("ok"));
	}

	@Test
	public void leadingDoubleSlashIsIgnored() throws Exception {
		// Act: e.g. a client joining "http://host:7890/" and "/chain/height", which NIS 0.6.102 answered
		final HttpResponse<String> response = this.send("GET", "//ok", null);

		// Assert:
		MatcherAssert.assertThat(response.statusCode(), IsEqual.equalTo(200));
		MatcherAssert.assertThat(response.body(), IsEqual.equalTo("ok"));
		assertCorsHeaders(response);
	}

	@Test
	public void repeatedSlashesInPathAreIgnored() throws Exception {
		// Act:
		final HttpResponse<String> response = this.send("GET", "///ok//", null);

		// Assert:
		MatcherAssert.assertThat(response.statusCode(), IsEqual.equalTo(200));
		MatcherAssert.assertThat(response.body(), IsEqual.equalTo("ok"));
	}

	@Test
	public void jettyLogsAreNotDiscarded() {
		// Assert: without an SLF4J provider, Jetty 12 logs to the no-operation logger
		MatcherAssert.assertThat(LoggerFactory.getILoggerFactory(), IsNot.not(IsInstanceOf.instanceOf(NOPLoggerFactory.class)));
	}

	// endregion

	// region error responses

	@Test
	public void sendErrorWithMessageReturnsJsonErrorWithoutMessage() throws Exception {
		// Act:
		final HttpResponse<String> response = this.send("GET", "/error-with-message", null);

		// Assert:
		assertJsonError(response, 400, "Bad Request");
	}

	@Test
	public void sendErrorWithoutMessageReturnsJsonError() throws Exception {
		// Act:
		final HttpResponse<String> response = this.send("GET", "/error-without-message", null);

		// Assert:
		assertJsonError(response, 400, "Bad Request");
	}

	@Test
	public void unknownPathReturnsJsonError() throws Exception {
		// Act:
		final HttpResponse<String> response = this.send("GET", "/missing", null);

		// Assert:
		assertJsonError(response, 404, "Not Found");
	}

	@Test
	public void unknownPathReturnsJsonErrorWhenClientAcceptsOnlyHtml() throws Exception {
		// Act:
		final HttpResponse<String> response = this.send("GET", "/missing", "text/html");

		// Assert:
		assertJsonError(response, 404, "Not Found");
	}

	@Test
	public void unknownPathReturnsJsonErrorWhenClientAcceptsNeitherHtmlNorJson() throws Exception {
		// Act:
		final HttpResponse<String> response = this.send("GET", "/missing", "image/png");

		// Assert:
		assertJsonError(response, 404, "Not Found");
	}

	@Test
	public void unsupportedPostReturnsJsonError() throws Exception {
		// Act:
		final HttpResponse<String> response = this.send("POST", "/ok", null);

		// Assert:
		assertJsonError(response, 405, "Method Not Allowed");

		// Spring 6+ adds its Allow header next to the one the CORS filter sets on every response (Spring 5 replaced it)
		MatcherAssert.assertThat(response.headers().allValues("Allow"), IsEqual.equalTo(Arrays.asList("GET, HEAD, POST, OPTIONS", "GET")));
	}

	@Test
	public void unhandledExceptionReturnsJsonError() throws Exception {
		// Act:
		final HttpResponse<String> response = this.send("GET", "/throws", null);

		// Assert:
		assertJsonError(response, 500, "Internal Server Error");
	}

	@Test
	public void unsupportedDeleteReturnsErrorWithoutBody() throws Exception {
		// Act:
		final HttpResponse<String> response = this.send("DELETE", "/ok", null);

		// Assert:
		MatcherAssert.assertThat(response.statusCode(), IsEqual.equalTo(405));
		MatcherAssert.assertThat(response.body(), IsEqual.equalTo(""));
		MatcherAssert.assertThat(response.headers().firstValue("Content-Type").isPresent(), IsEqual.equalTo(false));
		assertCorsHeaders(response);
	}

	@Test
	public void headErrorReturnsJsonHeadersWithoutBody() throws Exception {
		// Act:
		final HttpResponse<String> response = this.send("HEAD", "/missing", null);

		// Assert:
		MatcherAssert.assertThat(response.statusCode(), IsEqual.equalTo(404));
		MatcherAssert.assertThat(response.body(), IsEqual.equalTo(""));
		MatcherAssert.assertThat(response.headers().firstValue("Content-Type").orElse(null), IsEqual.equalTo("application/json"));
		assertCorsHeaders(response);
	}

	// endregion

	private HttpResponse<String> send(final String method, final String path, final String accept)
			throws IOException, InterruptedException {
		final HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(String.format("http://127.0.0.1:%d%s", this.port, path)))
				.method(method, HttpRequest.BodyPublishers.noBody());
		if (null != accept) {
			builder.header("Accept", accept);
		}

		return HttpClient.newHttpClient().send(builder.build(), HttpResponse.BodyHandlers.ofString());
	}

	private HttpResponse<String> sendWithAcceptEncoding(final String path, final String acceptEncoding)
			throws IOException, InterruptedException {
		final HttpRequest request = HttpRequest.newBuilder(URI.create(String.format("http://127.0.0.1:%d%s", this.port, path)))
				.header("Accept-Encoding", acceptEncoding).build();
		return HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
	}

	private static void assertCorsHeaders(final HttpResponse<String> response) {
		MatcherAssert.assertThat(response.headers().firstValue("Access-Control-Allow-Origin").orElse(null), IsEqual.equalTo("*"));
		MatcherAssert.assertThat(response.headers().firstValue("Access-Control-Allow-Headers").orElse(null),
				IsEqual.equalTo("Content-Type"));
	}

	private static void assertJsonError(final HttpResponse<String> response, final int status, final String error) {
		MatcherAssert.assertThat(response.statusCode(), IsEqual.equalTo(status));
		MatcherAssert.assertThat(response.headers().firstValue("Content-Type").orElse(null), IsEqual.equalTo("application/json"));
		MatcherAssert.assertThat(response.headers().firstValue("Cache-Control").orElse(null),
				IsEqual.equalTo("must-revalidate,no-cache,no-store"));
		MatcherAssert.assertThat(response.headers().firstValue("Content-Length").orElse(null),
				IsEqual.equalTo(String.valueOf(response.body().length())));
		MatcherAssert.assertThat(response.body().endsWith("}\r\n"), IsEqual.equalTo(true));
		assertCorsHeaders(response);

		final JSONObject json = (JSONObject) JSONValue.parse(response.body());
		MatcherAssert.assertThat(json.keySet(), IsEqual.equalTo(new HashSet<>(Arrays.asList("timeStamp", "error", "message", "status"))));
		MatcherAssert.assertThat(json.get("status"), IsEqual.equalTo(status));
		MatcherAssert.assertThat(json.get("error"), IsEqual.equalTo(error));
		MatcherAssert.assertThat(json.get("message"), IsNull.nullValue());
		MatcherAssert.assertThat(json.get("timeStamp"), IsInstanceOf.instanceOf(Integer.class));
	}

	// region TestWebConfig

	@Configuration
	@EnableWebMvc
	public static class TestWebConfig {
		@Bean
		public TestController testController() {
			return new TestController();
		}
	}

	@RestController
	public static class TestController {
		private static final String JSON = String.format("{\"data\":\"%s\"}", "a".repeat(1000));

		@GetMapping(value = "/json", produces = "application/json")
		public String json() {
			return JSON;
		}

		@PostMapping("/length")
		public String length(@RequestBody final byte[] body) {
			return String.valueOf(body.length);
		}

		@GetMapping("/ok")
		public String ok() {
			return "ok";
		}

		@GetMapping("/error-with-message")
		public void errorWithMessage(final HttpServletResponse response) throws IOException {
			response.sendError(400, "bad things");
		}

		@GetMapping("/error-without-message")
		public void errorWithoutMessage(final HttpServletResponse response) throws IOException {
			response.sendError(400);
		}

		@GetMapping("/throws")
		public void throwsException() {
			throw new IllegalStateException("boom");
		}
	}

	// endregion
}
