package org.nem.core.connect;

import org.apache.hc.client5.http.async.methods.*;
import org.nem.core.serialization.Deserializer;
import org.nem.core.utils.*;

/**
 * Strategy for coercing an HTTP response into a Deserializer.
 */
public abstract class HttpDeserializerResponseStrategy implements HttpResponseStrategy<Deserializer> {

	@Override
	public Deserializer coerce(final SimpleHttpRequest request, final SimpleHttpResponse response) {
		final int statusCode = response.getCode();
		final byte[] responseBytes = null == response.getBodyBytes() ? new byte[0] : response.getBodyBytes();

		if (statusCode != HttpStatus.OK.value()) {
			final String message = String.format("Peer returned %s with error: <%s>", statusCode, StringEncoder.getString(responseBytes));
			throw new FatalPeerException(message);
		}

		return this.coerce(responseBytes);
	}

	/**
	 * Coerces the raw response bytes into a deserializer.
	 *
	 * @param responseBytes The raw response bytes.
	 * @return The deserializer.
	 */
	protected abstract Deserializer coerce(final byte[] responseBytes);
}
