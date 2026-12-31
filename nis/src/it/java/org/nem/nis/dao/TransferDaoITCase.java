package org.nem.nis.dao;

import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

@ContextConfiguration(classes = TestConfHardDisk.class)
@ExtendWith(SpringExtension.class)
public class TransferDaoITCase {
	private static final Logger LOGGER = Logger.getLogger(TransferDaoITCase.class.getName());

	@Autowired
	TransferDao transferDao;

	@Autowired
	TestDatabase database;

	@Test
	public void getTransactionsForAccountItCase() {
		// Arrange:
		final int numRounds = 10;
		this.database.load();

		// Act:
		this.getTransactionsForAccountSpeedTest(numRounds);
	}

	private void getTransactionsForAccountSpeedTest(final int numRounds) {
		final long start = System.currentTimeMillis();
		for (int i = 0; i < numRounds; i++) {
			this.transferDao.getTransactionsForAccountUsingId(this.database.getRandomAccount(), null, ReadOnlyTransferDao.TransferType.ALL,
					25);
		}

		final long stop = System.currentTimeMillis();
		LOGGER.warning(String.format("getTransactionsForAccountUsingId needed %dms", (stop - start) / numRounds));
	}
}
