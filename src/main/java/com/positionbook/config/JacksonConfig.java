package com.positionbook.config;

import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.cfg.CoercionAction;
import tools.jackson.databind.cfg.CoercionInputShape;
import tools.jackson.databind.type.LogicalType;

/**
 * Makes reading of JSON strict. Numbers and booleans are not turned into text, so an account sent as
 * {@code 123} or {@code true} is rejected, just as a quantity sent as text already is.
 *
 * @author Sanjay Bhargav Gullipalli
 */
@Configuration
public class JacksonConfig {

	/**
	 * By default Jackson accepts {@code 123} for a text field and reads it as "123". This refuses it.
	 */
	@Bean
	JsonMapperBuilderCustomizer strictTextCoercion() {
		return builder -> builder.withCoercionConfig(LogicalType.Textual, config -> config
				.setCoercion(CoercionInputShape.Integer, CoercionAction.Fail)
				.setCoercion(CoercionInputShape.Float, CoercionAction.Fail)
				.setCoercion(CoercionInputShape.Boolean, CoercionAction.Fail));
	}

}
