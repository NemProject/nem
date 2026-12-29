package org.nem.specific.deploy;

import java.util.*;
import org.nem.core.serialization.AccountLookup;
import org.nem.deploy.*;
import org.nem.nis.boot.NisPeerNetworkHost;
import org.nem.nis.controller.interceptors.*;
import org.nem.nis.service.BlockChainLastBlockLayer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.*;
import org.springframework.http.converter.HttpMessageConverters;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.*;

/**
 * Class supplying Spring MVC configuration.
 */
@Configuration
@ComponentScan(basePackages = {
		"org.nem.nis.controller", "org.nem.nis.a"
})
// @EnableWebMvc // this cannot be present, when using WebMvcConfigurationSupport
public class NisWebAppInitializer extends WebMvcConfigurationSupport {
	@Autowired
	private AccountLookup accountLookup;

	@Autowired
	private NisPeerNetworkHost host;

	@Autowired
	private NisConfiguration nisConfiguration;

	@Autowired
	private BlockChainLastBlockLayer lastBlockLayer;

	@Autowired
	private LocalHostDetector localHostDetector;

	@Override
	protected void configureMessageConverters(final HttpMessageConverters.ServerBuilder builder) {
		// custom converters go ahead of the default converters, which the builder already registers
		addConvertersForPolicy(builder, new JsonSerializationPolicy(this.accountLookup));
		addConvertersForPolicy(builder, new BinarySerializationPolicy(this.accountLookup));

		// Jackson (pulled in by Flyway) would bean-serialize any object, e.g. the node with its private key
		builder.configureMessageConvertersList(converters -> converters.removeIf(JacksonJsonHttpMessageConverter.class::isInstance));
	}

	private static void addConvertersForPolicy(final HttpMessageConverters.ServerBuilder builder, final SerializationPolicy policy) {
		builder.addCustomConverter(new DeserializerHttpMessageConverter(policy));
		builder.addCustomConverter(new SerializableEntityHttpMessageConverter(policy));
		builder.addCustomConverter(new DeserializableEntityMessageConverter(policy));
	}

	@Override
	protected void addInterceptors(final InterceptorRegistry registry) {
		registry.addInterceptor(new LocalHostInterceptor(this.localHostDetector));
		registry.addInterceptor(this.createAuditInterceptor());
		registry.addInterceptor(new BlockLoadingInterceptor(this.lastBlockLayer));
		super.addInterceptors(registry);
	}

	private HandlerInterceptor createAuditInterceptor() {
		return new AuditInterceptor(Arrays.asList(this.nisConfiguration.getNonAuditedApiPaths()), this.host.getIncomingAudits());
	}
}
