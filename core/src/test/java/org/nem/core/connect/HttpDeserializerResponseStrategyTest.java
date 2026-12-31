package org.nem.core.connect;

import java.io.ByteArrayInputStream;
import org.apache.http.*;
import org.apache.http.client.methods.HttpRequestBase;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.nem.core.test.ConnectUtils;

public class HttpDeserializerResponseStrategyTest {

	@Test
	public void coerceThrowsFatalPeerExceptionOnHttpError() throws Exception {
		Assertions.assertThrows(FatalPeerException.class, () -> {
			// Arrange:
			final HttpDeserializerResponseStrategy strategy = new HttpJsonResponseStrategy(null);
			final HttpResponse response = Mockito.mock(HttpResponse.class);
			ConnectUtils.mockStatusCode(response, 500);

			final HttpEntity entity = Mockito.mock(HttpEntity.class);
			final ByteArrayInputStream inputStream = new ByteArrayInputStream(new byte[]{});
			Mockito.when(response.getEntity()).thenReturn(entity);
			Mockito.when(entity.getContent()).thenReturn(inputStream);

			// Act:
			strategy.coerce(Mockito.mock(HttpRequestBase.class), response);
		});
	}

	@Test
	public void coerceThrowsFatalPeerExceptionOnIoError() throws Exception {
		Assertions.assertThrows(FatalPeerException.class, () -> {
			// Arrange:
			final HttpDeserializerResponseStrategy strategy = new HttpJsonResponseStrategy(null);

			// Act:
			ConnectUtils.coerceStreamWithIoError(strategy);
		});
	}
}
