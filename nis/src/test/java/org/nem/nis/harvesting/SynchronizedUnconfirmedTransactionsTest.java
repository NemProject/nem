package org.nem.nis.harvesting;

import org.junit.jupiter.api.Nested;
import org.nem.nis.cache.ReadOnlyNisCache;

public class SynchronizedUnconfirmedTransactionsTest {

	@Nested
	public class SynchronizedUnconfirmedTransactionsMultisigTest extends UnconfirmedTransactionsMultisigTest {
		@Override
		public UnconfirmedTransactions createUnconfirmedTransactions(final UnconfirmedStateFactory unconfirmedStateFactory,
				final ReadOnlyNisCache nisCache) {
			return SynchronizedUnconfirmedTransactionsTest.createUnconfirmedTransactions(unconfirmedStateFactory, nisCache);
		}
	}

	@Nested
	public class SynchronizedUnconfirmedTransactionsFilterTest extends UnconfirmedTransactionsFilterTest {
		@Override
		public UnconfirmedTransactions createUnconfirmedTransactions(final UnconfirmedStateFactory unconfirmedStateFactory,
				final ReadOnlyNisCache nisCache) {
			return SynchronizedUnconfirmedTransactionsTest.createUnconfirmedTransactions(unconfirmedStateFactory, nisCache);
		}
	}

	@Nested
	public class SynchronizedUnconfirmedTransactionsStateDelegationTest extends UnconfirmedTransactionsStateDelegationTest {
		@Override
		public UnconfirmedTransactions createUnconfirmedTransactions(final UnconfirmedStateFactory unconfirmedStateFactory,
				final ReadOnlyNisCache nisCache) {
			return SynchronizedUnconfirmedTransactionsTest.createUnconfirmedTransactions(unconfirmedStateFactory, nisCache);
		}
	}

	@Nested
	public class SynchronizedUnconfirmedTransactionsOtherTest extends UnconfirmedTransactionsOtherTest {
		@Override
		public UnconfirmedTransactions createUnconfirmedTransactions(final UnconfirmedStateFactory unconfirmedStateFactory,
				final ReadOnlyNisCache nisCache) {
			return SynchronizedUnconfirmedTransactionsTest.createUnconfirmedTransactions(unconfirmedStateFactory, nisCache);
		}
	}

	private static UnconfirmedTransactions createUnconfirmedTransactions(final UnconfirmedStateFactory unconfirmedStateFactory,
			final ReadOnlyNisCache nisCache) {
		return new SynchronizedUnconfirmedTransactions(new DefaultUnconfirmedTransactions(unconfirmedStateFactory, nisCache));
	}
}
