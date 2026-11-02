package org.nem.core.model.primitive;

import org.hamcrest.MatcherAssert;
import org.hamcrest.core.IsEqual;
import org.junit.jupiter.api.*;

public class ClusterIdTest {

	// region constructor

	@Test
	public void cannotBeCreatedAroundNegativeId() {
		Assertions.assertThrows(IllegalArgumentException.class, () -> {
			// Act:
			new ClusterId(-1);
		});
	}

	@Test
	public void canBeCreatedAroundZeroId() {
		// Act:
		final ClusterId id = new ClusterId(0);

		// Assert:
		MatcherAssert.assertThat(id.getValue(), IsEqual.equalTo(0));
	}

	@Test
	public void canBeCreatedAroundPositiveId() {
		// Act:
		final ClusterId id = new ClusterId(1);

		// Assert:
		MatcherAssert.assertThat(id.getValue(), IsEqual.equalTo(1));
	}

	@Test
	public void canBeCreatedFromNodeId() {
		// Act:
		final ClusterId id = new ClusterId(new NodeId(1));

		// Assert:
		MatcherAssert.assertThat(id.getValue(), IsEqual.equalTo(1));
	}

	// endregion
}
