package org.nem.nis.dao;

import java.util.Collection;
import java.util.stream.Collectors;
import org.hibernate.*;
import org.hibernate.query.Query;
import org.nem.core.model.Address;

/**
 * Helper class containing functions to facilitate working with dao classes.
 */
public class DaoUtils {

	/**
	 * Gets the account id for a given address.
	 *
	 * @param session The session.
	 * @param address The address.
	 * @return The account id.
	 */
	public static Long getAccountId(final Session session, final Address address) {
		final Query<Long> query = session.createNativeQuery("select id as accountId from accounts WHERE printablekey=:address", Long.class) // preserve-newline
				.setParameter("address", address.getEncoded());
		return query.uniqueResult();
	}

	/**
	 * Gets the account ids for given addresses.
	 *
	 * @param session The session.
	 * @param addresses The addresses.
	 * @return The account ids.
	 */
	public static Collection<Long> getAccountIds(final Session session, final Collection<Address> addresses) {
		final Query<Long> query = session
				.createNativeQuery("SELECT id AS accountId FROM accounts WHERE printableKey in (:addresses)", Long.class)
				.setParameterList("addresses", addresses.stream().map(Address::toString).collect(Collectors.toList()));
		return query.list();
	}
}
