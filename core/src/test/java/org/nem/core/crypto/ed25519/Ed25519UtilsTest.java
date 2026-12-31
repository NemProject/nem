package org.nem.core.crypto.ed25519;

import java.math.BigInteger;
import org.hamcrest.MatcherAssert;
import org.hamcrest.core.IsEqual;
import org.junit.jupiter.api.*;
import org.nem.core.crypto.PrivateKey;
import org.nem.core.test.Utils;

public class Ed25519UtilsTest {

	// region prepareForScalarMultiply

	@Test
	public void prepareForScalarMultiplyReturnsClampedValue() {
		// Arrange:
		final PrivateKey privateKey = new PrivateKey(new BigInteger(Utils.generateRandomBytes(32)));

		// Act:
		final byte[] a = Ed25519Utils.prepareForScalarMultiply(privateKey).getRaw();

		// Assert:
		MatcherAssert.assertThat(a[31] & 0x40, IsEqual.equalTo(0x40));
		MatcherAssert.assertThat(a[31] & 0x80, IsEqual.equalTo(0x0));
		MatcherAssert.assertThat(a[0] & 0x7, IsEqual.equalTo(0x0));
	}

	// endregion
}
