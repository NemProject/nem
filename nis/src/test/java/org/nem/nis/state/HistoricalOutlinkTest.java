package org.nem.nis.state;

import java.util.NoSuchElementException;
import org.hamcrest.MatcherAssert;
import org.hamcrest.core.*;
import org.junit.jupiter.api.*;
import org.nem.core.model.primitive.*;
import org.nem.core.test.Utils;

public class HistoricalOutlinkTest {
	@Test
	public void historicalOutlinkCanBeConstructed() {
		// Arrange:
		final HistoricalOutlink historicalOutlink = new HistoricalOutlink(new BlockHeight(1234));

		// Assert:
		MatcherAssert.assertThat(historicalOutlink.getHeight(), IsEqual.equalTo(new BlockHeight(1234)));
		MatcherAssert.assertThat(historicalOutlink.size(), IsEqual.equalTo(0));
	}

	// region add

	@Test
	public void canAddOutlinkToHistoricalOutlink() {
		// Arrange:
		final BlockHeight blockHeight = new BlockHeight(1234);
		final HistoricalOutlink historicalOutlink = new HistoricalOutlink(blockHeight);

		// Act:
		historicalOutlink.add(new AccountLink(blockHeight, Amount.fromNem(789), Utils.generateRandomAddress()));

		// Assert:
		MatcherAssert.assertThat(historicalOutlink.getHeight(), IsEqual.equalTo(blockHeight));
		MatcherAssert.assertThat(historicalOutlink.size(), IsEqual.equalTo(1));
	}

	@Test
	public void canAddOutlinksToHistoricalOutlink() {
		// Arrange:
		final BlockHeight blockHeight = new BlockHeight(1234);
		final HistoricalOutlink historicalOutlink = new HistoricalOutlink(blockHeight);

		// Act:
		historicalOutlink.add(new AccountLink(blockHeight, Amount.fromNem(789), Utils.generateRandomAddress()));
		historicalOutlink.add(new AccountLink(blockHeight, Amount.fromNem(456), Utils.generateRandomAddress()));

		// Assert:
		MatcherAssert.assertThat(historicalOutlink.getHeight(), IsEqual.equalTo(blockHeight));
		MatcherAssert.assertThat(historicalOutlink.size(), IsEqual.equalTo(2));
	}

	// endregion

	// region remove

	@Test
	public void canRemoveAddedOutlinksToHistoricalOutlink() {
		// Arrange:
		final BlockHeight blockHeight = new BlockHeight(1234);
		final HistoricalOutlink historicalOutlink = new HistoricalOutlink(blockHeight);
		final AccountLink accountLink1 = new AccountLink(blockHeight, Amount.fromNem(789), Utils.generateRandomAddress());
		final AccountLink accountLink2 = new AccountLink(blockHeight, Amount.fromNem(456), Utils.generateRandomAddress());

		// Act:
		historicalOutlink.add(accountLink1);
		historicalOutlink.add(accountLink2);
		historicalOutlink.remove(accountLink2);
		historicalOutlink.remove(accountLink1);

		// Assert:
		MatcherAssert.assertThat(historicalOutlink.getHeight(), IsEqual.equalTo(blockHeight));
		MatcherAssert.assertThat(historicalOutlink.size(), IsEqual.equalTo(0));
	}

	@Test
	public void removingOutlinksInWrongOrderThrowsException() {
		Assertions.assertThrows(IllegalArgumentException.class, () -> {
			// Arrange:
			final BlockHeight blockHeight = new BlockHeight(1234);
			final HistoricalOutlink historicalOutlink = new HistoricalOutlink(blockHeight);
			final AccountLink accountLink1 = new AccountLink(blockHeight, Amount.fromNem(789), Utils.generateRandomAddress());
			final AccountLink accountLink2 = new AccountLink(blockHeight, Amount.fromNem(456), Utils.generateRandomAddress());

			// Act:
			historicalOutlink.add(accountLink1);
			historicalOutlink.add(accountLink2);
			historicalOutlink.remove(accountLink1);
			historicalOutlink.remove(accountLink2);

			// Assert:
			MatcherAssert.assertThat(historicalOutlink.getHeight(), IsEqual.equalTo(blockHeight));
			MatcherAssert.assertThat(historicalOutlink.size(), IsEqual.equalTo(0));
		});
	}

	@Test
	public void removingFromEmptyThrowsException() {
		Assertions.assertThrows(NoSuchElementException.class, () -> {
			// Arrange:
			final BlockHeight blockHeight = new BlockHeight(1234);
			final HistoricalOutlink historicalOutlink = new HistoricalOutlink(blockHeight);
			final AccountLink accountLink1 = new AccountLink(blockHeight, Amount.fromNem(789), Utils.generateRandomAddress());

			// Act:
			historicalOutlink.remove(accountLink1);

			// Assert:
			MatcherAssert.assertThat(historicalOutlink.getHeight(), IsEqual.equalTo(blockHeight));
			MatcherAssert.assertThat(historicalOutlink.size(), IsEqual.equalTo(0));
		});
	}

	// endregion

	// region copy

	@Test
	public void copyCopiesHeightAndOutlinks() {
		// Arrange:
		final BlockHeight blockHeight = new BlockHeight(1234);
		final HistoricalOutlink historicalOutlink = new HistoricalOutlink(blockHeight);
		historicalOutlink.add(new AccountLink(blockHeight, Amount.fromNem(789), Utils.generateRandomAddress()));
		historicalOutlink.add(new AccountLink(blockHeight, Amount.fromNem(456), Utils.generateRandomAddress()));

		// Act:
		final HistoricalOutlink copy = historicalOutlink.copy();

		// Assert:
		MatcherAssert.assertThat(copy.getHeight(), IsEqual.equalTo(new BlockHeight(1234)));
		MatcherAssert.assertThat(copy.size(), IsEqual.equalTo(2));
		MatcherAssert.assertThat(copy.getOutlinks().get(0), IsSame.sameInstance(historicalOutlink.getOutlinks().get(0)));
		MatcherAssert.assertThat(copy.getOutlinks().get(1), IsSame.sameInstance(historicalOutlink.getOutlinks().get(1)));
	}

	@Test
	public void copyCreatesDeepCopyOfOutlinksList() {
		// Arrange:
		final BlockHeight blockHeight = new BlockHeight(1234);
		final HistoricalOutlink historicalOutlink = new HistoricalOutlink(blockHeight);
		historicalOutlink.add(new AccountLink(blockHeight, Amount.fromNem(789), Utils.generateRandomAddress()));
		historicalOutlink.add(new AccountLink(blockHeight, Amount.fromNem(456), Utils.generateRandomAddress()));

		// Act:
		final HistoricalOutlink copy = historicalOutlink.copy();
		copy.add(new AccountLink(blockHeight, Amount.fromNem(111), Utils.generateRandomAddress()));

		// Assert:
		MatcherAssert.assertThat(historicalOutlink.size(), IsEqual.equalTo(2));
		MatcherAssert.assertThat(copy.size(), IsEqual.equalTo(3));
	}

	// endregion
}
