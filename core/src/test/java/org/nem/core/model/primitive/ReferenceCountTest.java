package org.nem.core.model.primitive;

import org.hamcrest.MatcherAssert;
import org.hamcrest.core.IsEqual;
import org.junit.jupiter.api.*;

public class ReferenceCountTest {

	// region constructor

	@Test
	public void cannotBeCreatedAroundNegativeReferenceCount() {
		Assertions.assertThrows(IllegalArgumentException.class, () -> {
			// Act:
			new ReferenceCount(-1);
		});
	}

	@Test
	public void canBeCreatedAroundZeroReferenceCount() {
		// Act:
		final ReferenceCount refCount = new ReferenceCount(0);

		// Assert:
		MatcherAssert.assertThat(refCount.getRaw(), IsEqual.equalTo(0L));
	}

	@Test
	public void canBeCreatedAroundPositiveReferenceCount() {
		// Act:
		final ReferenceCount refCount = new ReferenceCount(1);

		// Assert:
		MatcherAssert.assertThat(refCount.getRaw(), IsEqual.equalTo(1L));
	}

	// endregion

	// region increment/decrement

	@Test
	public void referenceCountCanBeIncremented() {
		// Arrange:
		final ReferenceCount refCount = new ReferenceCount(17);

		// Act:
		final ReferenceCount result = refCount.increment();

		// Assert:
		MatcherAssert.assertThat(result, IsEqual.equalTo(new ReferenceCount(18)));
	}

	@Test
	public void referenceCountCanBeDecrementedIfPositive() {
		// Arrange:
		final ReferenceCount refCount = new ReferenceCount(17);

		// Act:
		final ReferenceCount result = refCount.decrement();

		// Assert:
		MatcherAssert.assertThat(result, IsEqual.equalTo(new ReferenceCount(16)));
	}

	@Test
	public void referenceCountCannotBeDecrementedIfZero() {
		Assertions.assertThrows(IllegalArgumentException.class, () -> {
			// Arrange:
			final ReferenceCount refCount = new ReferenceCount(0);

			// Act:
			refCount.decrement();
		});
	}

	// endregion
}
