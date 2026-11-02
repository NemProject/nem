package org.nem.core.serialization.primitive;

import org.junit.jupiter.api.Nested;
import org.nem.core.serialization.*;

public class BinaryPrimitiveTruncationTest {

	@Nested
	public class BytesTruncationTest extends AbstractBytesTruncationTest<BinarySerializer, BinaryDeserializer> {

		public BytesTruncationTest() {
			super(new BinarySerializationPolicy());
		}
	}

	@Nested
	public class StringTruncationTest extends AbstractStringTruncationTest<BinarySerializer, BinaryDeserializer> {

		public StringTruncationTest() {
			super(new BinarySerializationPolicy());
		}
	}
}
