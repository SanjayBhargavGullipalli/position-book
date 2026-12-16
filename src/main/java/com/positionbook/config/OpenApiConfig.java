package com.positionbook.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The title and version of the generated API document. The version comes from the pom.
 *
 * @author Sanjay Bhargav Gullipalli
 */
@Configuration
public class OpenApiConfig {

	/**
	 * Builds the title and version shown in the generated API document. The version comes from the build.
	 */
	@Bean
	OpenAPI positionBookOpenApi(@Value("${app.version}") String version) {
		return new OpenAPI().info(new Info()
				.title("Position Book API")
				.description("Processes trade events and returns real time positions, held in memory.")
				.version(version));
	}

}
