package org.nem.core.serialization.primitive;

import org.junit.jupiter.api.Nested;
import org.nem.core.serialization.*;

public class BinaryPrimitiveSerializationTest {

	@Nested
	public class IntegerSerializationTest extends AbstractIntegerSerializationTest<BinarySerializer, BinaryDeserializer> {

		public IntegerSerializationTest() {
			super(new BinarySerializationPolicy());
		}
	}

	@Nested
	public class LongSerializationTest extends AbstractLongSerializationTest<BinarySerializer, BinaryDeserializer> {

		public LongSerializationTest() {
			super(new BinarySerializationPolicy());
		}
	}

	@Nested
	public class DoubleSerializationTest extends AbstractDoubleSerializationTest<BinarySerializer, BinaryDeserializer> {

		public DoubleSerializationTest() {
			super(new BinarySerializationPolicy());
		}
	}

	@Nested
	public class BigIntegerSerializationTest extends AbstractBigIntegerSerializationTest<BinarySerializer, BinaryDeserializer> {

		public BigIntegerSerializationTest() {
			super(new BinarySerializationPolicy());
		}
	}

	@Nested
	public class BytesSerializationTest extends AbstractBytesSerializationTest<BinarySerializer, BinaryDeserializer> {

		public BytesSerializationTest() {
			super(new BinarySerializationPolicy());
		}
	}

	@Nested
	public class StringSerializationTest extends AbstractStringSerializationTest<BinarySerializer, BinaryDeserializer> {

		public StringSerializationTest() {
			super(new BinarySerializationPolicy());
		}
	}

	@Nested
	public class TruncatedBytesSerializationTest extends AbstractTruncatedBytesSerializationTest<BinarySerializer, BinaryDeserializer> {

		public TruncatedBytesSerializationTest() {
			super(new BinarySerializationPolicy());
		}
	}

	@Nested
	public class TruncatedStringSerializationTest extends AbstractTruncatedStringSerializationTest<BinarySerializer, BinaryDeserializer> {

		public TruncatedStringSerializationTest() {
			super(new BinarySerializationPolicy());
		}
	}

	@Nested
	public class ObjectSerializationTest extends AbstractObjectSerializationTest<BinarySerializer, BinaryDeserializer> {

		public ObjectSerializationTest() {
			super(new BinarySerializationPolicy());
		}
	}

	@Nested
	public class ObjectArraySerializationTest extends AbstractObjectArraySerializationTest<BinarySerializer, BinaryDeserializer> {

		public ObjectArraySerializationTest() {
			super(new BinarySerializationPolicy());
		}
	}
}
