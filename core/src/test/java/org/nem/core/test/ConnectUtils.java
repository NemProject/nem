package org.nem.core.test;

import org.apache.hc.client5.http.async.methods.*;
import org.apache.hc.core5.http.ContentType;
import org.mockito.Mockito;
import org.nem.core.connect.*;
import org.nem.core.serialization.Deserializer;

/**
 * Static class containing test utilities shared across the connect package.
 */
public class ConnectUtils {

	/**
	 * Creates a deserializer using the specified strategy around the specified bytes.
	 *
	 * @param serializedBytes The bytes.
	 * @param strategy The strategy.
	 * @return The deserializer.
	 */
	public static Deserializer coerceDeserializer(final byte[] serializedBytes, final HttpDeserializerResponseStrategy strategy) {
		return coerce(200, serializedBytes, strategy);
	}

	/**
	 * Coerces a response with the specified status code and body using the specified strategy.
	 *
	 * @param statusCode The status code.
	 * @param body The body.
	 * @param strategy The strategy.
	 * @param <T> The type of the coerced result.
	 * @return The coerced result.
	 */
	public static <T> T coerce(final int statusCode, final byte[] body, final HttpResponseStrategy<T> strategy) {
		final SimpleHttpResponse response = SimpleHttpResponse.create(statusCode, body, ContentType.APPLICATION_JSON);
		return strategy.coerce(Mockito.mock(SimpleHttpRequest.class), response);
	}
}
