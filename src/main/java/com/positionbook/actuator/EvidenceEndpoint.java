package com.positionbook.actuator;

import com.positionbook.constants.ApiConstants;
import org.springframework.boot.actuate.endpoint.annotation.Endpoint;
import org.springframework.boot.actuate.endpoint.annotation.ReadOperation;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Serves the test evidence, the sample event streams run on the application, as an HTML page at
 * /actuator/evidence.
 *
 * @author Sanjay Bhargav Gullipalli
 */
@Component
@Endpoint(id = ApiConstants.EVIDENCE_ENDPOINT_ID)
public class EvidenceEndpoint {

	private final String page;

	/**
	 * Loads the page once at start-up, so each request only returns text.
	 */
	public EvidenceEndpoint() throws IOException {
		this.page = new ClassPathResource(ApiConstants.EVIDENCE_PAGE).getContentAsString(StandardCharsets.UTF_8);
	}

	/**
	 * Returns the stored evidence page.
	 */
	@ReadOperation(produces = "text/html")
	public String evidence() {
		return page;
	}

}
