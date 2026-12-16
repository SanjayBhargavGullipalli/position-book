package com.positionbook;

import com.positionbook.constants.ApiConstants;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The API document is generated from the code, so these tests guard what clients are told.
 *
 * @author Sanjay Bhargav Gullipalli
 */
@SpringBootTest
@AutoConfigureMockMvc
class OpenApiDocumentTest {

	private static final String DOCUMENT = "/v3/api-docs";

	@Autowired
	private MockMvc mvc;

	/**
	 * The title and the version, which comes from the pom, appear in the document.
	 */
	@Test
	void carriesTheBuildVersion() throws Exception {
		mvc.perform(get(DOCUMENT))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.info.title").value("Position Book API"))
				.andExpect(jsonPath("$.info.version").value("1.0.0"));
	}

	/**
	 * Each endpoint lists the status codes it can return, and errors use the problem media type.
	 */
	@Test
	void describesBothEndpointsAndTheirErrors() throws Exception {
		mvc.perform(get(DOCUMENT))
				.andExpect(jsonPath("$.paths['/api/v1/trade-events'].post.responses.keys()")
						.value(containsInAnyOrder("200", "400", "409", "415", "500")))
				.andExpect(jsonPath("$.paths['/api/v1/positions/{account}/{security}'].get.responses.keys()")
						.value(containsInAnyOrder("200", "400", "404", "500")))
				.andExpect(jsonPath("$.paths['/api/v1/trade-events'].post.responses['400'].content"
						+ "['application/problem+json']").exists());
	}

	/**
	 * Requests and responses both use the correlationId, and neither has a server-assigned key.
	 */
	@Test
	void eventsUseTheCorrelationIdAndNothingElseToIdentifyThemselves() throws Exception {
		mvc.perform(get(DOCUMENT))
				.andExpect(jsonPath("$.components.schemas.TradeEventRequest.properties.correlationId").exists())
				.andExpect(jsonPath("$.components.schemas.TradeEvent.properties.correlationId").exists())
				.andExpect(jsonPath("$.components.schemas.TradeEvent.properties.orderNumber").doesNotExist())
				.andExpect(jsonPath("$.components.schemas.TradeEvent.properties.sequence").doesNotExist());
	}

	/**
	 * The /actuator/swagger page is HTML and links to both Swagger UI and the document.
	 */
	@Test
	void theActuatorPageLinksToSwaggerUiAndTheDocument() throws Exception {
		mvc.perform(get("/actuator/swagger"))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
				.andExpect(content().string(containsString(ApiConstants.SWAGGER_UI_PATH)))
				.andExpect(content().string(containsString(ApiConstants.OPENAPI_DOCUMENT_PATH)));
	}

	/**
	 * The Swagger UI page itself can be opened.
	 */
	@Test
	void swaggerUiIsServed() throws Exception {
		mvc.perform(get(ApiConstants.SWAGGER_UI_PATH))
				.andExpect(status().isOk());
	}

}
