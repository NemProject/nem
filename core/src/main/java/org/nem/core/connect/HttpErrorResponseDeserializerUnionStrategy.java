package org.nem.core.connect;

import java.nio.charset.StandardCharsets;
import net.minidev.json.JSONValue;
import org.apache.hc.client5.http.async.methods.*;
import org.nem.core.serialization.DeserializationContext;

/**
 * Strategy for coercing an HTTP response into an ErrorResponseDeserializerUnion.
 */
public class HttpErrorResponseDeserializerUnionStrategy implements HttpResponseStrategy<ErrorResponseDeserializerUnion> {

	private final DeserializationContext context;

	/**
	 * Creates a new HTTP ErrorResponseDeserializerUnion response strategy.
	 *
	 * @param context The deserialization context to use when deserializing responses.
	 */
	public HttpErrorResponseDeserializerUnionStrategy(final DeserializationContext context) {
		this.context = context;
	}

	@Override
	public ErrorResponseDeserializerUnion coerce(final SimpleHttpRequest request, final SimpleHttpResponse response) {
		final String body = null == response.getBodyBytes() ? "" : new String(response.getBodyBytes(), StandardCharsets.UTF_8);
		return new ErrorResponseDeserializerUnion(response.getCode(), JSONValue.parse(body), this.context);
	}

	@Override
	public String getSupportedContentType() {
		return "application/json";
	}
}
