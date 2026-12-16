package com.positionbook;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Checks which Actuator endpoints are reachable. Only health, metrics, swagger and evidence may be
 * exposed, because endpoints such as env and heapdump can leak internal data.
 *
 * @author Sanjay Bhargav Gullipalli
 */
@SpringBootTest
@AutoConfigureMockMvc
class ActuatorExposureTest {

	@Autowired
	private MockMvc mvc;

	/**
	 * The allowed endpoints answer 200, and the dangerous ones answer 404.
	 */
	@ParameterizedTest
	@CsvSource({"health,200", "metrics,200", "swagger,200", "evidence,200", "env,404", "heapdump,404", "beans,404"})
	void exposesOnlyHealthMetricsSwaggerAndEvidence(String endpoint, int expectedStatus) throws Exception {
		mvc.perform(get("/actuator/" + endpoint))
				.andExpect(status().is(expectedStatus));
	}

	/**
	 * The evidence endpoint returns the HTML page.
	 */
	@Test
	void servesTheTestEvidenceAsHtml() throws Exception {
		mvc.perform(get("/actuator/evidence"))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
				.andExpect(content().string(containsString("Test Evidence")))
				.andExpect(content().string(containsString("correlationId")));
	}

}
