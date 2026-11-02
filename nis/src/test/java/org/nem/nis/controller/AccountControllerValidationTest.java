package org.nem.nis.controller;

import org.junit.jupiter.api.*;
import org.mockito.Mockito;
import org.nem.core.crypto.*;
import org.nem.core.model.Address;
import org.nem.core.serialization.JsonSerializer;
import org.nem.core.time.SystemTimeProvider;
import org.nem.deploy.*;
import org.nem.nis.cache.ReadOnlyAccountStateCache;
import org.nem.nis.controller.interceptors.LocalHostDetector;
import org.nem.nis.harvesting.*;
import org.nem.nis.service.AccountIo;
import org.nem.nis.state.AccountState;
import org.nem.specific.deploy.NisConfiguration;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/**
 * Sends private key requests through Spring MVC, so that the tests fail if the binder's private key validators stop running.
 */
public class AccountControllerValidationTest {
	private static final String[] PRIVATE_KEY_PATHS = new String[]{
			"/account/unlock", "/account/lock", "/local/account/isunlocked"
	};

	@Test
	public void remoteRequestWithNonRemoteHarvesterKeyIsRejected() throws Exception {
		// Arrange:
		final TestContext context = new TestContext(false);

		// Act + Assert:
		for (final String path : PRIVATE_KEY_PATHS) {
			context.post(path).andExpect(MockMvcResultMatchers.status().isUnauthorized());
		}

		Mockito.verifyNoInteractions(context.unlockedAccounts);
	}

	@Test
	public void requestWithNonConfiguredAddressIsRejected() throws Exception {
		// Arrange:
		final TestContext context = new TestContext(true, Address.fromPublicKey(new KeyPair().getPublicKey()));

		// Act + Assert:
		for (final String path : PRIVATE_KEY_PATHS) {
			context.post(path).andExpect(MockMvcResultMatchers.status().isUnauthorized());
		}

		Mockito.verifyNoInteractions(context.unlockedAccounts);
	}

	@Test
	public void localRequestWithConfiguredAddressIsAccepted() throws Exception {
		// Arrange:
		final TestContext context = new TestContext(true);
		context.allowKeyAddress();
		Mockito.when(context.unlockedAccounts.addUnlockedAccount(Mockito.any())).thenReturn(UnlockResult.SUCCESS);

		// Act:
		context.post("/account/unlock").andExpect(MockMvcResultMatchers.status().isOk());

		// Assert:
		Mockito.verify(context.unlockedAccounts, Mockito.only()).addUnlockedAccount(Mockito.any());
	}

	private static class TestContext {
		private final KeyPair keyPair = new KeyPair();
		private final UnlockedAccounts unlockedAccounts = Mockito.mock(UnlockedAccounts.class);
		private final NisConfiguration nisConfiguration = Mockito.mock(NisConfiguration.class);
		private final MockMvc mockMvc;

		public TestContext(final boolean isLocal, final Address... allowedAddresses) {
			final LocalHostDetector localHostDetector = Mockito.mock(LocalHostDetector.class);
			Mockito.when(localHostDetector.isLocal(Mockito.any())).thenReturn(isLocal);

			// a new account is not a remote harvester
			final ReadOnlyAccountStateCache accountStateCache = Mockito.mock(ReadOnlyAccountStateCache.class);
			Mockito.when(accountStateCache.findStateByAddress(Mockito.any()))
					.thenAnswer(invocation -> new AccountState(invocation.getArgument(0)));

			Mockito.when(this.nisConfiguration.getAllowedHarvesterAddresses()).thenReturn(allowedAddresses);

			final AccountController controller = new AccountController(Mockito.mock(UnconfirmedTransactionsFilter.class),
					this.unlockedAccounts, Mockito.mock(AccountIo.class), accountStateCache);
			final JsonSerializationPolicy policy = new JsonSerializationPolicy(null);
			this.mockMvc = MockMvcBuilders.standaloneSetup(controller)
					.setControllerAdvice(new BinderControllerAdvice(localHostDetector, accountStateCache, this.nisConfiguration),
							new ExceptionControllerAdvice(new SystemTimeProvider()))
					.setMessageConverters(new DeserializableEntityMessageConverter(policy),
							new SerializableEntityHttpMessageConverter(policy))
					.build();
		}

		public void allowKeyAddress() {
			final Address address = Address.fromPublicKey(this.keyPair.getPublicKey());
			Mockito.when(this.nisConfiguration.getAllowedHarvesterAddresses()).thenReturn(new Address[]{
					address
			});
		}

		public ResultActions post(final String path) throws Exception {
			final String body = JsonSerializer.serializeToJson(this.keyPair.getPrivateKey()).toJSONString();
			return this.mockMvc.perform(MockMvcRequestBuilders.post(path).contentType(MediaType.APPLICATION_JSON).content(body));
		}
	}
}
