package org.nem.deploy;

import jakarta.servlet.http.*;
import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.util.List;
import java.util.function.Consumer;
import net.minidev.json.*;
import org.eclipse.jetty.ee11.servlet.*;
import org.eclipse.jetty.server.*;
import org.hamcrest.MatcherAssert;
import org.hamcrest.core.*;
import org.junit.jupiter.api.*;
import org.mockito.Mockito;
import org.nem.core.connect.ErrorResponse;
import org.nem.core.serialization.JsonDeserializer;
import org.nem.core.time.*;

public class JsonErrorHandlerTest {
	private static final TimeInstant CURRENT_TIME = new TimeInstant(84);

	@Test
	public void nothingIsWrittenIfHttpMethodIsUnsupported() throws Exception {
		// Act:
		final HttpResponse<String> response = send("DELETE", handler -> {
		});

		// Assert:
		MatcherAssert.assertThat(response.statusCode(), IsEqual.equalTo(400));
		MatcherAssert.assertThat(response.body(), IsEqual.equalTo(""));
		MatcherAssert.assertThat(response.headers().firstValue("Content-Type").isPresent(), IsEqual.equalTo(false));
	}

	@Test
	public void responseHeadersAreWrittenCorrectlyWhenCacheControlIsSpecified() throws Exception {
		// Act:
		final HttpResponse<String> response = send("GET", handler -> handler.setCacheControl("foo"));

		// Assert:
		MatcherAssert.assertThat(response.headers().firstValue("Content-Type").orElse(null), IsEqual.equalTo("application/json"));
		MatcherAssert.assertThat(response.headers().allValues("Cache-Control"), IsEqual.equalTo(List.of("foo")));
	}

	@Test
	public void responseHeadersAreWrittenCorrectlyWhenCacheControlIsNotSpecified() throws Exception {
		// Act:
		final HttpResponse<String> response = send("GET", handler -> handler.setCacheControl(null));

		// Assert:
		MatcherAssert.assertThat(response.headers().firstValue("Content-Type").orElse(null), IsEqual.equalTo("application/json"));
		MatcherAssert.assertThat(response.headers().firstValue("Cache-Control").isPresent(), IsEqual.equalTo(false));
	}

	@Test
	public void responseContentLengthIsWrittenCorrectly() throws Exception {
		// Act:
		final HttpResponse<String> response = send("GET", handler -> {
		});

		// Assert:
		MatcherAssert.assertThat(response.headers().firstValue("Content-Length").orElse(null),
				IsEqual.equalTo(String.valueOf(response.body().length())));
	}

	@Test
	public void jsonBodyEndsWithTerminatingNewLine() throws Exception {
		// Act:
		final HttpResponse<String> response = send("GET", handler -> {
		});

		// Assert:
		MatcherAssert.assertThat(response.body().endsWith("\r\n"), IsEqual.equalTo(true));
	}

	@Test
	public void jsonBodyIsCorrect() throws Exception {
		// Act:
		final HttpResponse<String> response = send("GET", handler -> {
		});
		final ErrorResponse errorResponse = new ErrorResponse(new JsonDeserializer((JSONObject) JSONValue.parse(response.body()), null));

		// Assert: the message passed to sendError is not returned
		MatcherAssert.assertThat(errorResponse.getTimeStamp(), IsEqual.equalTo(CURRENT_TIME));
		MatcherAssert.assertThat(errorResponse.getStatus(), IsEqual.equalTo(400));
		MatcherAssert.assertThat(errorResponse.getError(), IsEqual.equalTo("Bad Request"));
		MatcherAssert.assertThat(errorResponse.getMessage(), IsNull.nullValue());
	}

	private static HttpResponse<String> send(final String method, final Consumer<JsonErrorHandler> configureHandler) throws Exception {
		final TimeProvider timeProvider = Mockito.mock(TimeProvider.class);
		Mockito.when(timeProvider.getCurrentTime()).thenReturn(CURRENT_TIME);
		final JsonErrorHandler handler = new JsonErrorHandler(timeProvider);
		configureHandler.accept(handler);

		final Server server = new Server();
		final ServerConnector connector = new ServerConnector(server);
		connector.setPort(0);
		server.addConnector(connector);

		final ServletContextHandler context = new ServletContextHandler();
		context.addServlet(new ServletHolder(new BadRequestServlet()), "/*");
		context.setErrorHandler(handler);
		server.setHandler(context);
		server.start();
		try {
			final URI uri = URI.create(String.format("http://127.0.0.1:%d/", connector.getLocalPort()));
			final HttpRequest request = HttpRequest.newBuilder(uri).method(method, HttpRequest.BodyPublishers.noBody()).build();
			return HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
		} finally {
			server.stop();
		}
	}

	private static class BadRequestServlet extends HttpServlet {
		private static final long serialVersionUID = 1L;

		@Override
		protected void service(final HttpServletRequest request, final HttpServletResponse response) throws IOException {
			response.sendError(400, "bad things");
		}
	}
}
