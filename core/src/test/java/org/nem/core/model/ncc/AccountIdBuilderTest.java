package org.nem.core.model.ncc;

import org.hamcrest.MatcherAssert;
import org.hamcrest.core.IsEqual;
import org.junit.jupiter.api.*;
import org.nem.core.model.Address;
import org.nem.core.test.Utils;

public class AccountIdBuilderTest {

	@Test
	public void accountIdCanBeBuilt() {
		// Arrange:
		final Address address = Utils.generateRandomAddress();
		final AccountIdBuilder builder = new AccountIdBuilder();

		// Act:
		builder.setAddress(address.getEncoded());
		final AccountId accountId = builder.build();

		// Assert:
		MatcherAssert.assertThat(accountId.getAddress(), IsEqual.equalTo(address));
	}
}
