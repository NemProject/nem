package org.nem.core.node;

import java.math.BigInteger;
import java.net.*;
import org.hamcrest.MatcherAssert;
import org.hamcrest.core.*;
import org.junit.jupiter.api.*;
import org.nem.core.test.*;

public class NodeEndpointTest {

	// region constructor

	@Test
	public void ctorCanCreateNewNodeEndpoint() throws Exception {
		// Act:
		final NodeEndpoint endpoint = new NodeEndpoint("ftp", "10.8.8.2", 12);

		// Assert:
		final URL expectedUrl = URI.create("ftp://10.8.8.2:12/").toURL();
		MatcherAssert.assertThat(endpoint.getBaseUrl(), IsEqual.equalTo(expectedUrl));
	}

	@Test
	public void nodeEndpointCanBeCreatedFromHost() throws Exception {
		// Act:
		final NodeEndpoint endpoint = NodeEndpoint.fromHost("10.8.8.2");

		// Assert:
		final URL expectedUrl = URI.create("http://10.8.8.2:7890/").toURL();
		MatcherAssert.assertThat(endpoint.getBaseUrl(), IsEqual.equalTo(expectedUrl));
	}

	@Test
	public void nodeEndpointCanBeRoundTripped() throws Exception {
		// Arrange:
		final NodeEndpoint originalEndpoint = new NodeEndpoint("ftp", "10.8.8.2", 12);

		// Act:
		final NodeEndpoint endpoint = new NodeEndpoint(Utils.roundtripSerializableEntity(originalEndpoint, null));

		// Assert:
		final URL expectedUrl = URI.create("ftp://10.8.8.2:12/").toURL();
		MatcherAssert.assertThat(endpoint.getBaseUrl(), IsEqual.equalTo(expectedUrl));
	}

	// region invalid parameters

	@Test
	public void ctorFailsIfProtocolIsInvalid() throws Exception {
		Assertions.assertThrows(InvalidNodeEndpointException.class, () -> {
			// Act:
			new NodeEndpoint("xyz", "10.8.8.2", 12);
		});
	}

	@Test
	public void ctorFailsIfProtocolIsHostIsInvalid() throws Exception {
		Assertions.assertThrows(InvalidNodeEndpointException.class, () -> {
			// Act:
			new NodeEndpoint("ftp", "10.8.8.2.1", 12);
		});
	}

	// endregion

	// region host name resolution

	@Test
	public void blankHostResolvesToLocalHost() throws Exception {
		// Assert:
		assertHostNameResolvesTo(null, "localhost");
		assertHostNameResolvesTo("", "localhost");
		assertHostNameResolvesTo("  \t ", "localhost");
	}

	private static void assertHostNameResolvesTo(final String hostName, final String expectedHostName) {
		// Act:
		final NodeEndpoint endpoint = new NodeEndpoint("ftp", hostName, 12);

		// Assert:
		MatcherAssert.assertThat(endpoint.getBaseUrl().getHost(), IsEqual.equalTo(expectedHostName));
	}

	// endregion

	// region url

	@Test
	public void urlBracketsIpv6Addresses() {
		// Act:
		final NodeEndpoint endpoint = new NodeEndpoint("http", "::1", 7890);

		// Assert:
		MatcherAssert.assertThat(endpoint.getBaseUrl().toString(), IsEqual.equalTo("http://[::1]:7890/"));
	}

	@Test
	public void cannotCreateEndpointWithProtocolContainingUrlDelimiters() {
		// Assert: a url built around any of these would point at a different host or path
		for (final String protocol : new String[]{
				"http://other.example.com/x?", "http://user@", "http://127.0.0.1:7890/#", "http:"
		}) {
			ExceptionAssert.assertThrows(v -> new NodeEndpoint(protocol, "127.0.0.1", 7890), InvalidNodeEndpointException.class);
		}
	}

	// endregion

	// region isLocal

	@Test
	public void localhostIsDetectedAsLocal() {
		// Assert:
		assertAddressIsLocal("localhost", true);
	}

	@Test
	public void localIpv4AddressIsDetectedAsLocal() {
		// Assert:
		assertAddressIsLocal("127.0.0.1", true);
	}

	@Test
	public void localIpv6AddressIsDetectedAsLocal() {
		// Assert:
		assertAddressIsLocal("0:0:0:0:0:0:0:1", true);
	}

	@Test
	public void otherAddressesAreDetectedAsRemote() {
		// Assert:
		assertAddressIsLocal("194.66.82.11", false);
		assertAddressIsLocal("127.0.0.10", false);
		assertAddressIsLocal("0:0:0:0:0:0:0:10", false);
	}

	private static void assertAddressIsLocal(final String host, final boolean isHostLocal) {
		// Arrange:
		final NodeEndpoint endpoint = new NodeEndpoint("ftp", host, 1234);

		// Act:
		final boolean result = endpoint.isLocal();

		// Assert:
		MatcherAssert.assertThat(result, IsEqual.equalTo(isHostLocal));
	}

	// endregion

	// region equals / hashCode

	@Test
	public void equalsOnlyReturnsTrueForEquivalentObjects() {
		// Arrange:
		final NodeEndpoint endpoint = new NodeEndpoint("ftp", "10.8.8.2", 12);

		// Assert:
		MatcherAssert.assertThat(new NodeEndpoint("ftp", "10.8.8.2", 12), IsEqual.equalTo(endpoint));
		MatcherAssert.assertThat(new NodeEndpoint("http", "10.8.8.2", 12), IsNot.not(IsEqual.equalTo(endpoint)));
		MatcherAssert.assertThat(new NodeEndpoint("ftp", "10.8.8.1", 12), IsNot.not(IsEqual.equalTo(endpoint)));
		MatcherAssert.assertThat(new NodeEndpoint("ftp", "10.8.8.2", 13), IsNot.not(IsEqual.equalTo(endpoint)));
		MatcherAssert.assertThat(null, IsNot.not(IsEqual.equalTo(endpoint)));
		MatcherAssert.assertThat(new BigInteger("1235"), IsNot.not(IsEqual.equalTo((Object) endpoint)));
	}

	@Test
	public void endpointsWithEquivalentHostNamesAreEqual() {
		// Arrange:
		final NodeEndpoint endpointWithHostIp = new NodeEndpoint("http", "127.0.0.1", 12);
		final NodeEndpoint endpointWithHostName = new NodeEndpoint("http", "localhost", 12);

		// Assert:
		MatcherAssert.assertThat(endpointWithHostIp, IsEqual.equalTo(endpointWithHostName));
		MatcherAssert.assertThat(endpointWithHostIp.hashCode(), IsEqual.equalTo(endpointWithHostName.hashCode()));
	}

	@Test
	public void endpointsWithEquivalentHostNamesAreEqualAfterDeserialization() {
		// Arrange:
		final NodeEndpoint endpointWithHostIp = new NodeEndpoint(
				Utils.roundtripSerializableEntity(new NodeEndpoint("http", "127.0.0.1", 12), null));
		final NodeEndpoint endpointWithHostName = new NodeEndpoint(
				Utils.roundtripSerializableEntity(new NodeEndpoint("http", "localhost", 12), null));

		// Assert:
		MatcherAssert.assertThat(endpointWithHostIp, IsEqual.equalTo(endpointWithHostName));
		MatcherAssert.assertThat(endpointWithHostIp.hashCode(), IsEqual.equalTo(endpointWithHostName.hashCode()));
	}

	@Test
	public void hashCodesAreEqualForEquivalentObjects() {
		// Arrange:
		final NodeEndpoint endpoint = new NodeEndpoint("ftp", "10.8.8.2", 12);
		final int hashCode = endpoint.hashCode();

		// Assert:
		MatcherAssert.assertThat(new NodeEndpoint("ftp", "10.8.8.2", 12).hashCode(), IsEqual.equalTo(hashCode));
		MatcherAssert.assertThat(new NodeEndpoint("http", "10.8.8.2", 12).hashCode(), IsNot.not(IsEqual.equalTo(hashCode)));
		MatcherAssert.assertThat(new NodeEndpoint("ftp", "10.8.8.1", 12).hashCode(), IsNot.not(IsEqual.equalTo(hashCode)));
		MatcherAssert.assertThat(new NodeEndpoint("ftp", "10.8.8.2", 13).hashCode(), IsNot.not(IsEqual.equalTo(hashCode)));
	}

	@Test
	public void endpointCreatedAroundHostNameIsEquivalentToEndpointCreatedAroundResolvedAddress() {
		// Arrange:
		final NodeEndpoint endpoint1 = new NodeEndpoint("ftp", "localhost", 12);
		final NodeEndpoint endpoint2 = new NodeEndpoint("ftp", "127.0.0.1", 12);

		// Assert:
		MatcherAssert.assertThat(endpoint1, IsEqual.equalTo(endpoint2));
	}

	// endregion

	// region toString

	@Test
	public void toStringReturnsCorrectRepresentationWhenEndpointHasHostIp() {
		// Arrange:
		final NodeEndpoint endpoint = new NodeEndpoint("ftp", "127.0.0.1", 12);

		// Assert:
		MatcherAssert.assertThat(endpoint.toString(), IsEqual.equalTo("ftp://127.0.0.1:12/"));
	}

	@Test
	public void toStringReturnsCorrectRepresentationWhenEndpointHasHostName() {
		// Arrange:
		final NodeEndpoint endpoint = new NodeEndpoint("ftp", "localhost", 12);

		// Assert:
		MatcherAssert.assertThat(endpoint.toString(), IsEqual.equalTo("ftp://localhost:12/"));
	}

	// endregion
}
