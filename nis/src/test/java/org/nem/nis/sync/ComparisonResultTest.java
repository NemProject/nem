package org.nem.nis.sync;

import java.util.*;
import org.hamcrest.MatcherAssert;
import org.hamcrest.core.IsEqual;
import org.junit.jupiter.api.*;
import org.nem.core.model.primitive.BlockHeight;
import org.nem.peer.NodeInteractionResult;

public class ComparisonResultTest {

	// region Code

	@Test
	public void codeGetValueReturnsUnderlyingValue() {
		// Act:
		final ComparisonResult.Code code = ComparisonResult.Code.REMOTE_REPORTED_EQUAL_CHAIN_SCORE;

		// Assert:
		MatcherAssert.assertThat(code.getValue(), IsEqual.equalTo(5));
	}

	@Test
	public void isEvilOnlyReturnsTrueForEvilCodes() {
		for (final ComparisonResult.Code code : ComparisonResult.Code.values()) {
			// Assert: (check negative as an alternative to high bit check)
			MatcherAssert.assertThat(code.isEvil(), IsEqual.equalTo(code.getValue() < 0));
		}
	}

	// endregion

	@Test
	public void comparisonResultExposesAllConstructorParameters() {
		// Act:
		final ComparisonResult result = new ComparisonResult(ComparisonResult.Code.REMOTE_IS_NOT_SYNCED, 33, true, new BlockHeight(66));

		// Assert:
		MatcherAssert.assertThat(result.getCode(), IsEqual.equalTo(ComparisonResult.Code.REMOTE_IS_NOT_SYNCED));
		MatcherAssert.assertThat(result.getCommonBlockHeight(), IsEqual.equalTo(33L));
		MatcherAssert.assertThat(result.areChainsConsistent(), IsEqual.equalTo(true));
		MatcherAssert.assertThat(result.getRemoteHeight(), IsEqual.equalTo(new BlockHeight(66)));
	}

	@Test
	public void commonBlockHeightCannotBeAccessedWhenCodeIsNotRemoteNotSynced() {
		Assertions.assertThrows(UnsupportedOperationException.class, () -> {
			// Arrange:
			final ComparisonResult result = createResultWithCode(ComparisonResult.Code.REMOTE_IS_SYNCED);

			// Act:
			result.getCommonBlockHeight();
		});
	}

	@Test
	public void areChainsConsistentCannotBeAccessedWhenCodeIsNotRemoteNotSynced() {
		Assertions.assertThrows(UnsupportedOperationException.class, () -> {
			// Arrange:
			final ComparisonResult result = createResultWithCode(ComparisonResult.Code.REMOTE_IS_SYNCED);

			// Act:
			result.areChainsConsistent();
		});
	}

	@Test
	public void getRemoteHeightCannotBeAccessedWhenCodeIsRemoteHasNoBlocks() {
		Assertions.assertThrows(UnsupportedOperationException.class, () -> {
			// Arrange:
			final ComparisonResult result = createResultWithCode(ComparisonResult.Code.REMOTE_HAS_NO_BLOCKS);

			// Act:
			result.getRemoteHeight();
		});
	}

	private static ComparisonResult createResultWithCode(final ComparisonResult.Code code) {
		return new ComparisonResult(code, 33, true, new BlockHeight(66));
	}

	@Test
	public void canConvertComparisonResultToNodeInteractionResult() {
		// Arrange:
		final Set<ComparisonResult.Code> neutralCodes = new HashSet<>(Arrays.asList(ComparisonResult.Code.REMOTE_IS_SYNCED,
				ComparisonResult.Code.REMOTE_REPORTED_EQUAL_CHAIN_SCORE, ComparisonResult.Code.REMOTE_REPORTED_LOWER_CHAIN_SCORE));

		for (final ComparisonResult.Code code : ComparisonResult.Code.values()) {
			// Act:
			final NodeInteractionResult result = createResultWithCode(code).toNodeInteractionResult();

			// Assert:
			final NodeInteractionResult expectedResult = neutralCodes.contains(code)
					? NodeInteractionResult.NEUTRAL
					: NodeInteractionResult.FAILURE;
			MatcherAssert.assertThat(result, IsEqual.equalTo(expectedResult));
		}
	}
}
