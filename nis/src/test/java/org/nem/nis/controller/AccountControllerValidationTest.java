package org.nem.nis.controller;

import java.lang.annotation.Annotation;
import java.lang.reflect.*;
import java.util.*;
import org.hamcrest.MatcherAssert;
import org.hamcrest.core.IsEqual;
import org.junit.*;
import org.nem.core.crypto.PrivateKey;
import org.springframework.validation.annotation.ValidationAnnotationUtils;
import org.springframework.web.bind.annotation.RequestBody;

public class AccountControllerValidationTest {

	@Test
	public void privateKeyRequestBodiesAreValidated() {
		// Arrange: the binder's private key validators only run for parameters that request validation
		final List<String> methods = new ArrayList<>();
		final List<String> validatedMethods = new ArrayList<>();
		for (final Method method : AccountController.class.getDeclaredMethods()) {
			for (final Parameter parameter : method.getParameters()) {
				if (PrivateKey.class.equals(parameter.getType()) && parameter.isAnnotationPresent(RequestBody.class)) {
					methods.add(method.getName());
					if (Arrays.stream(parameter.getAnnotations()).anyMatch(AccountControllerValidationTest::isValidationAnnotation)) {
						validatedMethods.add(method.getName());
					}
				}
			}
		}

		// Assert:
		MatcherAssert.assertThat(methods.size(), IsEqual.equalTo(3));
		MatcherAssert.assertThat(validatedMethods, IsEqual.equalTo(methods));
	}

	private static boolean isValidationAnnotation(final Annotation annotation) {
		return null != ValidationAnnotationUtils.determineValidationHints(annotation);
	}
}
