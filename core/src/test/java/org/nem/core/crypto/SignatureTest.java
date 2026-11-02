package org.nem.core.crypto;

import java.math.BigInteger;
import net.minidev.json.JSONObject;
import org.hamcrest.MatcherAssert;
import org.hamcrest.core.*;
import org.junit.jupiter.api.*;
import org.nem.core.serialization.*;
import org.nem.core.test.Utils;

public class SignatureTest {

	// region constructor

	@Test
	public void bigIntegerCtorInitializesFields() {
		// Arrange:
		final BigInteger r = new BigInteger("99512345");
		final BigInteger s = new BigInteger("12351234");

		// Act:
		final Signature signature = new Signature(r, s);

		// Assert:
		MatcherAssert.assertThat(signature.getR(), IsEqual.equalTo(r));
		MatcherAssert.assertThat(signature.getS(), IsEqual.equalTo(s));
	}

	@Test
	public void byteArrayCtorInitializesFields() {
		// Arrange:
		final Signature originalSignature = createSignature("99512345", "12351234");

		// Act:
		final Signature signature = new Signature(originalSignature.getBytes());

		// Assert:
		MatcherAssert.assertThat(signature.getR(), IsEqual.equalTo(originalSignature.getR()));
		MatcherAssert.assertThat(signature.getS(), IsEqual.equalTo(originalSignature.getS()));
	}

	@Test
	public void binaryCtorInitializesFields() {
		// Arrange:
		final Signature originalSignature = createSignature("99512345", "12351234");

		// Act:
		final Signature signature = new Signature(originalSignature.getBinaryR(), originalSignature.getBinaryS());

		// Assert:
		MatcherAssert.assertThat(signature.getR(), IsEqual.equalTo(originalSignature.getR()));
		MatcherAssert.assertThat(signature.getS(), IsEqual.equalTo(originalSignature.getS()));
	}

	@Test
	public void bigIntegerCtorFailsIfRIsToLarge() {
		Assertions.assertThrows(IllegalArgumentException.class, () -> {
			// Arrange:
			final BigInteger r = BigInteger.ONE.shiftLeft(256);
			final BigInteger s = new BigInteger("12351234");

			// Act:
			new Signature(r, s);
		});
	}

	@Test
	public void bigIntegerCtorFailsIfSIsToLarge() {
		Assertions.assertThrows(IllegalArgumentException.class, () -> {
			// Arrange:
			final BigInteger r = new BigInteger("12351234");
			final BigInteger s = BigInteger.ONE.shiftLeft(256);

			// Act:
			new Signature(r, s);
		});
	}

	@Test
	public void byteArrayCtorFailsIfByteArrayIsTooSmall() {
		Assertions.assertThrows(IllegalArgumentException.class, () -> {
			// Act:
			new Signature(new byte[63]);
		});
	}

	@Test
	public void byteArrayCtorFailsIfByteArrayIsTooLarge() {
		Assertions.assertThrows(IllegalArgumentException.class, () -> {
			// Act:
			new Signature(new byte[65]);
		});
	}

	@Test
	public void binaryCtorFailsIfByteArrayOfRIsTooLarge() {
		Assertions.assertThrows(IllegalArgumentException.class, () -> {
			// Act:
			new Signature(new byte[33], new byte[32]);
		});
	}

	@Test
	public void binaryCtorFailsIfByteArrayOfSIsTooLarge() {
		Assertions.assertThrows(IllegalArgumentException.class, () -> {
			// Act:
			new Signature(new byte[32], new byte[33]);
		});
	}

	@Test
	public void byteArrayCtorSucceedsIfByteArrayIsCorrectLength() {
		// Act:
		final Signature signature = new Signature(new byte[64]);

		// Assert:
		MatcherAssert.assertThat(signature.getR(), IsEqual.equalTo(BigInteger.ZERO));
		MatcherAssert.assertThat(signature.getS(), IsEqual.equalTo(BigInteger.ZERO));
	}

	@Test
	public void binaryCtorSucceedsIfRAndSHaveCorrectLength() {
		// Act:
		final Signature signature = new Signature(new byte[32], new byte[32]);

		// Assert:
		MatcherAssert.assertThat(signature.getR(), IsEqual.equalTo(BigInteger.ZERO));
		MatcherAssert.assertThat(signature.getS(), IsEqual.equalTo(BigInteger.ZERO));
	}

	// endregion

	// region getBytes

	@Test
	public void getBytesReturns64Bytes() {
		// Assert:
		for (final Signature signature : this.createRoundtripTestSignatures()) {
			MatcherAssert.assertThat(signature.getBytes().length, IsEqual.equalTo(64));
		}
	}

	@Test
	public void canRoundtripBinarySignature() {
		// Assert:
		for (final Signature signature : this.createRoundtripTestSignatures()) {
			MatcherAssert.assertThat(new Signature(signature.getBytes()), IsEqual.equalTo(signature));
		}
	}

	private Signature[] createRoundtripTestSignatures() {
		return new Signature[]{
				createSignature(Utils.createString('F', 64), Utils.createString('0', 64)),
				createSignature(Utils.createString('0', 64), Utils.createString('F', 64)), createSignature("99512345", "12351234")
		};
	}

	// endregion

	// region getBinaryR / getBinaryS

	@Test
	public void getBinaryRReturnsRAsByteArray() {
		// Arrange:
		final byte[] originalR = new byte[32];
		originalR[15] = 123;
		final byte[] s = new byte[32];
		final Signature signature = new Signature(originalR, s);

		// Act:
		final byte[] r = signature.getBinaryR();

		// Assert:
		MatcherAssert.assertThat(r, IsEqual.equalTo(originalR));
	}

	@Test
	public void getBinarySReturnsSAsByteArray() {
		// Arrange:
		final byte[] r = new byte[32];
		final byte[] originalS = new byte[32];
		originalS[15] = 123;
		final Signature signature = new Signature(r, originalS);

		// Act:
		final byte[] s = signature.getBinaryS();

		// Assert:
		MatcherAssert.assertThat(s, IsEqual.equalTo(originalS));
	}

	// endregion

	// region equals / hashCode

	@Test
	public void equalsOnlyReturnsTrueForEquivalentObjects() {
		// Arrange:
		final Signature signature = createSignature(1235, 7789);

		// Assert:
		MatcherAssert.assertThat(createSignature(1235, 7789), IsEqual.equalTo(signature));
		MatcherAssert.assertThat(createSignature(1234, 7789), IsNot.not(IsEqual.equalTo(signature)));
		MatcherAssert.assertThat(createSignature(1235, 7790), IsNot.not(IsEqual.equalTo(signature)));
		MatcherAssert.assertThat(null, IsNot.not(IsEqual.equalTo(signature)));
		MatcherAssert.assertThat(new BigInteger("1235"), IsNot.not(IsEqual.equalTo((Object) signature)));
	}

	@Test
	public void hashCodesAreEqualForEquivalentObjects() {
		// Arrange:
		final Signature signature = createSignature(1235, 7789);
		final int hashCode = signature.hashCode();

		// Assert:
		MatcherAssert.assertThat(createSignature(1235, 7789).hashCode(), IsEqual.equalTo(hashCode));
		MatcherAssert.assertThat(createSignature(1234, 7789).hashCode(), IsNot.not(IsEqual.equalTo(hashCode)));
		MatcherAssert.assertThat(createSignature(1235, 7790).hashCode(), IsNot.not(IsEqual.equalTo(hashCode)));
	}

	// endregion

	// region inline serialization

	@Test
	public void canWriteSignature() {
		// Arrange:
		final JsonSerializer serializer = new JsonSerializer();
		final Signature signature = new Signature(new BigInteger("7A", 16), new BigInteger("A4F0", 16));

		// Act:
		Signature.writeTo(serializer, "Signature", signature);

		// Assert:
		final JSONObject object = serializer.getObject();
		MatcherAssert.assertThat(object.size(), IsEqual.equalTo(1));
		MatcherAssert.assertThat(object.get("Signature"), IsEqual.equalTo(signature.toString()));
	}

	@Test
	public void canRoundtripSignature() {
		// Arrange:
		final JsonSerializer serializer = new JsonSerializer();
		final Signature originalSignature = new Signature(new BigInteger("7A", 16), new BigInteger("A4F0", 16));

		// Act:
		Signature.writeTo(serializer, "Signature", originalSignature);

		final JsonDeserializer deserializer = Utils.createDeserializer(serializer.getObject());
		final Signature signature = Signature.readFrom(deserializer, "Signature");

		// Assert:
		MatcherAssert.assertThat(signature, IsEqual.equalTo(originalSignature));
	}

	// endregion

	// region toString

	@Test
	public void toStringReturnsHexRepresentation() {
		// Arrange:
		final Signature signature = createSignature(12, 513);

		// Assert:
		final String expectedSignature = "0c00000000000000000000000000000000000000000000000000000000000000"
				+ "0102000000000000000000000000000000000000000000000000000000000000";
		MatcherAssert.assertThat(signature.toString(), IsEqual.equalTo(expectedSignature));
	}

	// endregion

	private static Signature createSignature(final String r, final String s) {
		return new Signature(new BigInteger(r, 16), new BigInteger(s, 16));
	}

	private static Signature createSignature(final int r, final int s) {
		return new Signature(new BigInteger(String.format("%d", r)), new BigInteger(String.format("%d", s)));
	}
}
