package org.nem.nis.dbmodel;

import java.util.*;
import java.util.function.*;
import java.util.stream.*;
import org.hamcrest.MatcherAssert;
import org.hamcrest.core.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.provider.MethodSource;
import org.nem.core.model.*;
import org.nem.core.test.ParameterizedUtils;
import org.nem.nis.mappers.TransactionRegistry;
import org.nem.nis.test.DbTestUtils;

@SuppressWarnings("rawtypes")
public class DbBlockTest {

	@ParameterizedClass
	@MethodSource("data")
	@Nested
	public class PerTransaction {
		private final TransactionRegistry.Entry<? extends AbstractTransfer, ? extends Transaction> entry;

		public PerTransaction(final int type) {
			this.entry = TransactionRegistry.findByType(type);
		}

		public static Collection<Object[]> data() {
			return ParameterizedUtils.wrap(TransactionTypes.getBlockEmbeddableTypes());
		}

		@Test
		public void setBlockTransactionsFilterTransactionsWithNullSignature() {
			// Arrange:
			@SuppressWarnings("unchecked")
			final TransactionRegistry.Entry<AbstractBlockTransfer, ?> entry = (TransactionRegistry.Entry<AbstractBlockTransfer, ?>) this.entry;

			// Assert:
			assertTransactionsWithNullSignatureGetFiltered(entry.getFromBlock, entry.setInBlock,
					() -> DbTestUtils.createTransferDbModel(entry.dbModelClass));
		}

		private static <T extends AbstractBlockTransfer> void assertTransactionsWithNullSignatureGetFiltered(
				final Function<DbBlock, List<T>> getFromBlock, final BiConsumer<DbBlock, List<T>> setInBlock, final Supplier<T> activator) {
			// Arrange:
			final DbBlock dbBlock = new DbBlock();
			final List<T> dbTransactions = createTransactions(activator);
			addTransactionsWithNullSignature(dbTransactions, activator);

			// Act:
			setInBlock.accept(dbBlock, dbTransactions);

			// Assert:
			MatcherAssert.assertThat(getFromBlock.apply(dbBlock).size(), IsEqual.equalTo(10));
			getFromBlock.apply(dbBlock).stream().forEach(t -> MatcherAssert.assertThat(t.getSenderProof(), IsNull.notNullValue()));
		}

		private static <T extends AbstractBlockTransfer> List<T> createTransactions(final Supplier<T> activator) {
			return IntStream.range(0, 10).mapToObj(i -> {
				final T t = activator.get();
				t.setSenderProof(new byte[64]);
				return t;
			}).collect(Collectors.toList());
		}

		private static <T extends AbstractBlockTransfer> void addTransactionsWithNullSignature(final List<T> dbTransactions,
				final Supplier<T> activator) {
			dbTransactions.add(0, activator.get());
			dbTransactions.add(5, activator.get());
			dbTransactions.add(activator.get());
		}
	}
}
