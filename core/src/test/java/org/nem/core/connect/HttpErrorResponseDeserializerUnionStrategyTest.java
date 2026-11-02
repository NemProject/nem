package org.nem.core.connect;

import java.io.*;
import org.hamcrest.MatcherAssert;
import org.hamcrest.core.*;
import org.junit.jupiter.api.*;
import org.nem.core.serialization.*;
import org.nem.core.test.*;
import org.nem.core.time.TimeInstant;

public class HttpErrorResponseDeserializerUnionStrategyTest {

	private static void assertCanCoerceDeserializerWithString(final String s) throws IOException {
		// Arrange:
		final DeserializationContext context = new DeserializationContext(null);

		// Act:
		final ErrorResponseDeserializerUnion union = coerceUnion(200, JsonSerializer.serializeToBytes(new MockSerializableEntity(2, s, 12)),
				context);
		final MockSerializableEntity entity = new MockSerializableEntity(union.getDeserializer());

		// Assert:
		MatcherAssert.assertThat(union.getDeserializer().getContext(), IsSame.sameInstance(context));
		MatcherAssert.assertThat(entity, IsEqual.equalTo(new MockSerializableEntity(2, s, 12)));
	}

	@Test
	public void canCoerceDeserializer() throws IOException {
		// Assert:
		assertCanCoerceDeserializerWithString("foo");
	}

	@Test
	public void canCoerceDeserializerWithUnicodeString() throws IOException {
		// Assert:
		assertCanCoerceDeserializerWithString("タヌキップトラストから授与される名誉ある勲章。");
	}

	@Test
	public void canCoerceErrorResponse() throws IOException {
		// Act:
		final ErrorResponseDeserializerUnion union = coerceUnion(404,
				JsonSerializer.serializeToBytes(new ErrorResponse(new TimeInstant(3), "badness", 700)), null);
		final ErrorResponse response = union.getError();

		// Assert:
		MatcherAssert.assertThat(response.getMessage(), IsEqual.equalTo("badness"));
		MatcherAssert.assertThat(response.getStatus(), IsEqual.equalTo(700));
	}

	@Test
	public void canCoerceEmptyString() throws IOException {
		// Act:
		final ErrorResponseDeserializerUnion union = coerceUnion(404, "".getBytes(), null);

		// Assert:
		MatcherAssert.assertThat(union.hasBody(), IsEqual.equalTo(false));
	}

	private static ErrorResponseDeserializerUnion coerceUnion(final int statusCode, final byte[] serializedBytes,
			final DeserializationContext context) {
		return ConnectUtils.coerce(statusCode, serializedBytes, new HttpErrorResponseDeserializerUnionStrategy(context));
	}
}
