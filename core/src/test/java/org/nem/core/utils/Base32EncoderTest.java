package org.nem.core.utils;

import org.hamcrest.MatcherAssert;
import org.hamcrest.core.IsEqual;
import org.junit.jupiter.api.*;

public class Base32EncoderTest {

	private static final byte[] ENCODED_SIGMA_BYTES = new byte[]{
			0x53, 0x69, 0x67, 0x6D, 0x61
	};

	private static final byte[] ENCODED_CURRENCY_SYMBOLS_BYTES = new byte[]{
			0x24, (byte) 0xC2, (byte) 0xA2, (byte) 0xE2, (byte) 0x82, (byte) 0xAC
	};

	@Test
	public void stringCanBeConvertedToByteArray() {
		// Assert:
		MatcherAssert.assertThat(Base32Encoder.getBytes("KNUWO3LB"), IsEqual.equalTo(ENCODED_SIGMA_BYTES));
		MatcherAssert.assertThat(Base32Encoder.getBytes("ETBKFYUCVQ======"), IsEqual.equalTo(ENCODED_CURRENCY_SYMBOLS_BYTES));
	}

	@Test
	public void byteArrayCanBeConvertedToString() {
		// Assert:
		MatcherAssert.assertThat(Base32Encoder.getString(ENCODED_SIGMA_BYTES), IsEqual.equalTo("KNUWO3LB"));
		MatcherAssert.assertThat(Base32Encoder.getString(ENCODED_CURRENCY_SYMBOLS_BYTES), IsEqual.equalTo("ETBKFYUCVQ======"));
	}

	@Test
	public void malformedStringCannotBeDecoded() {
		Assertions.assertThrows(IllegalArgumentException.class, () -> {
			// Act:
			Base32Encoder.getBytes("BAD STRING)(*&^%$#@!");
		});
	}

	@Test
	public void stringCanContainPaddingAndWhitespace() {
		// Assert:
		MatcherAssert.assertThat(Base32Encoder.getBytes("  ETBKFYUCVQ======  "), IsEqual.equalTo(ENCODED_CURRENCY_SYMBOLS_BYTES));
	}
}
