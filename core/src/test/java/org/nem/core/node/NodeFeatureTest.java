package org.nem.core.node;

import java.util.*;
import org.hamcrest.MatcherAssert;
import org.hamcrest.core.IsEqual;
import org.junit.jupiter.api.*;
import org.nem.core.test.ExceptionAssert;

public class NodeFeatureTest {

	// region fromString

	@Test
	@SuppressWarnings("serial")
	public void fromStringCanParseValidNodeFeaturesStringRepresentation() {
		// Arrange:
		final Map<String, NodeFeature> expectedMappings = new HashMap<String, NodeFeature>() {
			{
				this.put("TRANSACTION_HASH_LOOKUP", NodeFeature.TRANSACTION_HASH_LOOKUP);
				this.put("HISTORICAL_ACCOUNT_DATA", NodeFeature.HISTORICAL_ACCOUNT_DATA);
				this.put("TRACK_EXPIRED_MOSAICS", NodeFeature.TRACK_EXPIRED_MOSAICS);
			}
		};

		// Act:
		for (final Map.Entry<String, NodeFeature> entry : expectedMappings.entrySet()) {
			final NodeFeature feature = NodeFeature.fromString(entry.getKey());

			// Assert:
			MatcherAssert.assertThat(feature, IsEqual.equalTo(entry.getValue()));
		}

		// Assert:
		MatcherAssert.assertThat(expectedMappings.size(), IsEqual.equalTo(NodeFeature.values().length));
	}

	@Test
	public void fromStringCannotParseInvalidNodeFeaturesStringRepresentation() {
		// Act:
		ExceptionAssert.assertThrows(v -> NodeFeature.fromString("BLAH"), IllegalArgumentException.class);
	}

	// endregion

	// region value / or / explode

	@Test
	public void valueReturnsUnderlyingValue() {
		// Act:
		final NodeFeature feature = NodeFeature.TRANSACTION_HASH_LOOKUP;

		// Assert:
		MatcherAssert.assertThat(feature.value(), IsEqual.equalTo(1));
	}

	@Test
	public void canBitwiseOrTogetherZeroFeatures() {
		// Act:
		final int value = NodeFeature.or();

		// Assert:
		MatcherAssert.assertThat(value, IsEqual.equalTo(0));
	}

	@Test
	public void canBitwiseOrTogetherSingleFeature() {
		// Act:
		final int value = NodeFeature.or(NodeFeature.HISTORICAL_ACCOUNT_DATA);

		// Assert:
		MatcherAssert.assertThat(value, IsEqual.equalTo(2));
	}

	@Test
	public void canBitwiseOrTogetherMultipleFeatures() {
		// Act:
		final int value = NodeFeature.or(NodeFeature.TRANSACTION_HASH_LOOKUP, NodeFeature.TRACK_EXPIRED_MOSAICS);

		// Assert:
		MatcherAssert.assertThat(value, IsEqual.equalTo(5));
	}

	@Test
	public void canExplodeZeroFeatures() {
		// Act:
		final NodeFeature[] features = NodeFeature.explode(0);

		// Assert:
		MatcherAssert.assertThat(features, IsEqual.equalTo(new NodeFeature[]{}));
	}

	@Test
	public void canExplodeOneFeature() {
		// Act:
		final NodeFeature[] features = NodeFeature.explode(2);

		// Assert:
		MatcherAssert.assertThat(features, IsEqual.equalTo(new NodeFeature[]{
				NodeFeature.HISTORICAL_ACCOUNT_DATA
		}));
	}

	@Test
	public void canExplodeMultipleFeatures() {
		// Act:
		final NodeFeature[] features = NodeFeature.explode(5);

		// Assert:
		MatcherAssert.assertThat(features, IsEqual.equalTo(new NodeFeature[]{
				NodeFeature.TRANSACTION_HASH_LOOKUP, NodeFeature.TRACK_EXPIRED_MOSAICS
		}));
	}

	// endregion
}
