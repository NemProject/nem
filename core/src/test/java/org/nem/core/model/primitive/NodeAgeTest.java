package org.nem.core.model.primitive;

import org.hamcrest.MatcherAssert;
import org.hamcrest.core.IsEqual;
import org.junit.jupiter.api.*;

public class NodeAgeTest {

	// region constructor

	@Test
	public void cannotBeCreatedFromNegativeValue() {
		Assertions.assertThrows(IllegalArgumentException.class, () -> {
			// Act:
			new NodeAge(-1);
		});
	}

	@Test
	public void canBeCreatedFromZeroValue() {
		// Act:
		final NodeAge nodeAge = new NodeAge(0);

		// Assert:
		MatcherAssert.assertThat(nodeAge.getRaw(), IsEqual.equalTo(0L));
	}

	@Test
	public void canBeCreatedFromPositiveValue() {
		// Act:
		final NodeAge nodeAge = new NodeAge(1);

		// Assert:
		MatcherAssert.assertThat(nodeAge.getRaw(), IsEqual.equalTo(1L));
	}

	// endregion

	// region increment

	@Test
	public void nodeAgeCanBeIncremented() {
		// Arrange:
		final NodeAge nodeAge = new NodeAge(23);

		// Act:
		final NodeAge result = nodeAge.increment();

		// Assert:
		MatcherAssert.assertThat(result, IsEqual.equalTo(new NodeAge(24L)));
	}

	// endregion
}
