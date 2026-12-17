package com.positionbook.config;

import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * By default Tomcat answers a path with an encoded slash ({@code %2F}) with its own HTML error page.
 * Letting the path through means the identifier check answers it with the usual JSON problem response.
 *
 * @author Sanjay Bhargav Gullipalli
 */
@Configuration
public class TomcatConfig {

	/**
	 * Keeps {@code %2F} in the path as it is. The account or security then fails the identifier pattern.
	 */
	@Bean
	WebServerFactoryCustomizer<TomcatServletWebServerFactory> passEncodedSlashThrough() {
		return factory -> factory.addConnectorCustomizers(connector -> connector.setEncodedSolidusHandling("passthrough"));
	}

}
