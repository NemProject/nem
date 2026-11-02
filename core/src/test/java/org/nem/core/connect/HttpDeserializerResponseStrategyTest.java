package org.nem.core.connect;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.nem.core.test.ConnectUtils;

public class HttpDeserializerResponseStrategyTest {

	@Test
	public void coerceThrowsFatalPeerExceptionOnHttpError() {
		// Arrange:
		final HttpDeserializerResponseStrategy strategy = new HttpJsonResponseStrategy(null);

		// Act + Assert:
		Assertions.assertThrows(FatalPeerException.class, () -> ConnectUtils.coerce(500, new byte[]{}, strategy));
	}
}
