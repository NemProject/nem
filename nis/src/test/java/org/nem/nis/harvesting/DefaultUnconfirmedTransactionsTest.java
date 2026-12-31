package org.nem.nis.harvesting;

import org.junit.jupiter.api.Nested;
import org.nem.nis.cache.ReadOnlyNisCache;

public class DefaultUnconfirmedTransactionsTest {

	@Nested
	public class DefaultUnconfirmedTransactionsMultisigTest extends UnconfirmedTransactionsMultisigTest {
		@Override
		public UnconfirmedTransactions createUnconfirmedTransactions(final UnconfirmedStateFactory unconfirmedStateFactory,
				final ReadOnlyNisCache nisCache) {
			return DefaultUnconfirmedTransactionsTest.createUnconfirmedTransactions(unconfirmedStateFactory, nisCache);
		}
	}

	@Nested
	public class DefaultUnconfirmedTransactionsFilterTest extends UnconfirmedTransactionsFilterTest {
		@Override
		public UnconfirmedTransactions createUnconfirmedTransactions(final UnconfirmedStateFactory unconfirmedStateFactory,
				final ReadOnlyNisCache nisCache) {
			return DefaultUnconfirmedTransactionsTest.createUnconfirmedTransactions(unconfirmedStateFactory, nisCache);
		}
	}

	@Nested
	public class DefaultUnconfirmedTransactionsStateDelegationTest extends UnconfirmedTransactionsStateDelegationTest {
		@Override
		public UnconfirmedTransactions createUnconfirmedTransactions(final UnconfirmedStateFactory unconfirmedStateFactory,
				final ReadOnlyNisCache nisCache) {
			return DefaultUnconfirmedTransactionsTest.createUnconfirmedTransactions(unconfirmedStateFactory, nisCache);
		}
	}

	@Nested
	public class DefaultUnconfirmedTransactionsOtherTest extends UnconfirmedTransactionsOtherTest {
		@Override
		public UnconfirmedTransactions createUnconfirmedTransactions(final UnconfirmedStateFactory unconfirmedStateFactory,
				final ReadOnlyNisCache nisCache) {
			return DefaultUnconfirmedTransactionsTest.createUnconfirmedTransactions(unconfirmedStateFactory, nisCache);
		}
	}

	private static UnconfirmedTransactions createUnconfirmedTransactions(final UnconfirmedStateFactory unconfirmedStateFactory,
			final ReadOnlyNisCache nisCache) {
		return new DefaultUnconfirmedTransactions(unconfirmedStateFactory, nisCache);
	}
}
