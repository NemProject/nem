package org.nem.nis.harvesting;

import org.hamcrest.MatcherAssert;
import org.hamcrest.core.IsNull;
import org.junit.jupiter.api.*;
import org.mockito.Mockito;
import org.nem.core.model.primitive.BlockHeight;
import org.nem.core.time.TimeProvider;
import org.nem.nis.ForkConfiguration;
import org.nem.nis.cache.NisCache;
import org.nem.nis.secret.BlockTransactionObserver;
import org.nem.nis.test.*;

public class UnconfirmedStateFactoryTest {

	@Test
	public void createCreatesNonNullState() {
		// Arrange:
		final UnconfirmedStateFactory factory = new UnconfirmedStateFactory(NisUtils.createTransactionValidatorFactory(),
				cache -> Mockito.mock(BlockTransactionObserver.class), Mockito.mock(TimeProvider.class), () -> BlockHeight.MAX,
				NisTestConstants.MAX_TRANSACTIONS_PER_BLOCK, new ForkConfiguration.Builder().build());

		// Act:
		final UnconfirmedState state = factory.create(Mockito.mock(NisCache.class), Mockito.mock(UnconfirmedTransactionsCache.class));

		// Assert:
		MatcherAssert.assertThat(state, IsNull.notNullValue());
	}
}
