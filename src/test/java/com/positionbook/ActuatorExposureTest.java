package com.positionbook;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Guards against an Actuator endpoint being opened by accident. */
@SpringBootTest
@AutoConfigureMockMvc
class ActuatorExposureTest {

	@Autowired
	private MockMvc mvc;

	@ParameterizedTest
	@CsvSource({"health,200", "metrics,200", "env,404", "heapdump,404", "beans,404"})
	void exposesOnlyHealthAndMetrics(String endpoint, int expectedStatus) throws Exception {
		mvc.perform(get("/actuator/" + endpoint))
				.andExpect(status().is(expectedStatus));
	}

}
