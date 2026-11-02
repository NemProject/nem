package org.nem.core.serialization.primitive;

import org.junit.jupiter.api.Nested;
import org.nem.core.serialization.*;

public class JsonPrimitiveTruncationTest {

	@Nested
	public class BytesTruncationTest extends AbstractBytesTruncationTest<JsonSerializer, JsonDeserializer> {

		public BytesTruncationTest() {
			super(new JsonSerializationPolicy());
		}
	}

	@Nested
	public class StringTruncationTest extends AbstractStringTruncationTest<JsonSerializer, JsonDeserializer> {

		public StringTruncationTest() {
			super(new JsonSerializationPolicy());
		}
	}
}
