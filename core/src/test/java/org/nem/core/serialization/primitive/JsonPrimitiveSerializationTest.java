package org.nem.core.serialization.primitive;

import org.junit.jupiter.api.Nested;
import org.nem.core.serialization.*;

public class JsonPrimitiveSerializationTest {

	@Nested
	public class IntegerSerializationTest extends AbstractIntegerSerializationTest<JsonSerializer, JsonDeserializer> {

		public IntegerSerializationTest() {
			super(new JsonSerializationPolicy());
		}
	}

	@Nested
	public class LongSerializationTest extends AbstractLongSerializationTest<JsonSerializer, JsonDeserializer> {

		public LongSerializationTest() {
			super(new JsonSerializationPolicy());
		}
	}

	@Nested
	public class DoubleSerializationTest extends AbstractDoubleSerializationTest<JsonSerializer, JsonDeserializer> {

		public DoubleSerializationTest() {
			super(new JsonSerializationPolicy());
		}
	}

	@Nested
	public class BigIntegerSerializationTest extends AbstractBigIntegerSerializationTest<JsonSerializer, JsonDeserializer> {

		public BigIntegerSerializationTest() {
			super(new JsonSerializationPolicy());
		}
	}

	@Nested
	public class BytesSerializationTest extends AbstractBytesSerializationTest<JsonSerializer, JsonDeserializer> {

		public BytesSerializationTest() {
			super(new JsonSerializationPolicy());
		}
	}

	@Nested
	public class StringSerializationTest extends AbstractStringSerializationTest<JsonSerializer, JsonDeserializer> {

		public StringSerializationTest() {
			super(new JsonSerializationPolicy());
		}
	}

	@Nested
	public class TruncatedBytesSerializationTest extends AbstractTruncatedBytesSerializationTest<JsonSerializer, JsonDeserializer> {

		public TruncatedBytesSerializationTest() {
			super(new JsonSerializationPolicy());
		}
	}

	@Nested
	public class TruncatedStringSerializationTest extends AbstractTruncatedStringSerializationTest<JsonSerializer, JsonDeserializer> {

		public TruncatedStringSerializationTest() {
			super(new JsonSerializationPolicy());
		}
	}

	@Nested
	public class ObjectSerializationTest extends AbstractObjectSerializationTest<JsonSerializer, JsonDeserializer> {

		public ObjectSerializationTest() {
			super(new JsonSerializationPolicy());
		}
	}

	@Nested
	public class ObjectArraySerializationTest extends AbstractObjectArraySerializationTest<JsonSerializer, JsonDeserializer> {

		public ObjectArraySerializationTest() {
			super(new JsonSerializationPolicy());
		}
	}
}
