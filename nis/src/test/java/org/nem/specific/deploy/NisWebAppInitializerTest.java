package org.nem.specific.deploy;

import java.util.List;
import org.hamcrest.MatcherAssert;
import org.hamcrest.core.IsEqual;
import org.junit.jupiter.api.*;
import org.nem.core.node.Node;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;

public class NisWebAppInitializerTest {

	@Test
	public void noConverterWritesEntitiesAsGenericJson() {
		// Arrange: Jackson (pulled in by Flyway) would bean-serialize any object, e.g. the node with its private key
		final List<HttpMessageConverter<?>> converters = new NisWebAppInitializer() {
			List<HttpMessageConverter<?>> converters() {
				return this.getMessageConverters();
			}
		}.converters();

		// Act:
		final boolean canWrite = converters.stream()
				.anyMatch(converter -> converter.canWrite(Node.class, MediaType.parseMediaType("application/vnd.x+json")));

		// Assert:
		MatcherAssert.assertThat(canWrite, IsEqual.equalTo(false));
	}
}
