package org.nem.deploy;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.eclipse.jetty.ee11.servlet.ErrorHandler;
import org.eclipse.jetty.http.MimeTypes;
import org.eclipse.jetty.server.*;
import org.eclipse.jetty.util.Callback;
import org.nem.core.connect.ErrorResponse;
import org.nem.core.serialization.JsonSerializer;
import org.nem.core.time.TimeProvider;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Custom error handler that returns JSON error responses in the same format as the ExceptionControllerAdvice.
 */
public class JsonErrorHandler extends ErrorHandler {
	private final TimeProvider timeProvider;

	/**
	 * Creates a new JSON error handler.
	 *
	 * @param timeProvider The time provider.
	 */
	@Autowired(required = true)
	public JsonErrorHandler(final TimeProvider timeProvider) {
		this.timeProvider = timeProvider;
	}

	@Override
	protected void generateResponse(final Request request, final Response response, final int code, final String message,
			final Throwable cause, final Callback callback) throws IOException {
		// always respond with JSON, whatever the Accept and Accept-Charset headers ask for
		// (the base class picks a format from those headers, and writes nothing when none of them matches)
		this.generateAcceptableResponse(request, response, callback, MimeTypes.Type.APPLICATION_JSON.asString(),
				List.of(StandardCharsets.UTF_8), code, message, cause);
	}

	@Override
	protected void writeErrorJson(final Request request, final PrintWriter writer, final int code, final String message,
			final Throwable cause) {
		// the message is always null: Jetty 9.4 never set the response reason that this handler used to read
		final ErrorResponse response = new ErrorResponse(this.timeProvider.getCurrentTime(), (String) null, code);
		final String jsonString = JsonSerializer.serializeToJson(response).toJSONString();
		writer.write(jsonString + "\r\n");
	}
}
