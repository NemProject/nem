package org.nem.core.crypto.secp256k1;

import org.hamcrest.MatcherAssert;
import org.hamcrest.core.IsEqual;
import org.junit.jupiter.api.*;
import org.nem.core.crypto.*;

public class SecP256K1KeyAnalyzerTest extends KeyAnalyzerTest {

	@Test
	public void compressedKeyMustHaveCorrectFirstByte() {
		// Arrange:
		final PublicKey publicKey = this.getCryptoEngine().createKeyGenerator().generateKeyPair().getPublicKey();
		final KeyAnalyzer analyzer = this.getKeyAnalyzer();

		// Assert:
		MatcherAssert.assertThat(analyzer.isKeyCompressed(this.createKeyWithFirstByte(publicKey, (byte) 1)), IsEqual.equalTo(false));
		MatcherAssert.assertThat(analyzer.isKeyCompressed(this.createKeyWithFirstByte(publicKey, (byte) 2)), IsEqual.equalTo(true));
		MatcherAssert.assertThat(analyzer.isKeyCompressed(this.createKeyWithFirstByte(publicKey, (byte) 3)), IsEqual.equalTo(true));
		MatcherAssert.assertThat(analyzer.isKeyCompressed(this.createKeyWithFirstByte(publicKey, (byte) 4)), IsEqual.equalTo(false));
	}

	private PublicKey createKeyWithFirstByte(final PublicKey key, final byte firstByte) {
		// Arrange:
		final byte[] modifiedPublicKey = new byte[key.getRaw().length];
		System.arraycopy(key.getRaw(), 0, modifiedPublicKey, 0, modifiedPublicKey.length);
		modifiedPublicKey[0] = firstByte;
		return new PublicKey(modifiedPublicKey);
	}

	@Override
	protected CryptoEngine getCryptoEngine() {
		return CryptoEngines.secp256k1Engine();
	}
}
