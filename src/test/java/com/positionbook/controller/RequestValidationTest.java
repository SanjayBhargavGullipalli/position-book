package com.positionbook.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Collections;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests input validation at the HTTP layer: what a client gets back for a malformed event, list,
 * body, content type or identifier. Every rejection is a 400 (415 for the wrong type) problem response.
 *
 * @author Sanjay Bhargav Gullipalli
 */
@SpringBootTest
@AutoConfigureMockMvc
class RequestValidationTest {

	private static final String EVENTS = "/api/v1/trade-events";

	@Autowired
	private MockMvc mvc;

	/** Single quotes stand for double quotes, to keep the rows readable. */
	@ParameterizedTest
	@CsvSource(delimiter = '|', quoteCharacter = '~', textBlock = """
			{'action':'BUY','account':'A','security':'S','quantity':1}               | events[0].correlationId: must not be null
			{'correlationId':0,'action':'BUY','account':'A','security':'S','quantity':1}        | events[0].correlationId: must be greater than or equal to 1
			{'correlationId':1,'account':'A','security':'S','quantity':1}                       | events[0].action: must not be null
			{'correlationId':1,'action':'HOLD','account':'A','security':'S','quantity':1}       | events[0].action: is not valid
			{'correlationId':1,'action':'BUY','security':'S','quantity':1}                      | events[0].account: must not be null
			{'correlationId':1,'action':'BUY','account':'A','quantity':1}                       | events[0].security: must not be null
			{'correlationId':1,'action':'BUY','account':'A','security':'S','quantity':10.7}     | events[0].quantity: is not valid
			{'correlationId':1,'action':'BUY','account':'A','security':'S','quantity':'10'}     | events[0].quantity: is not valid
			{'correlationId':1,'action':'BUY','account':'A','security':'S','quantity':1,'x':1}  | events[0].x: is not valid
			null                                                                     | events[0]: must not be null
			""")
	void rejectsAnInvalidEvent(String event, String expectedError) throws Exception {
		send("[" + event.replace('\'', '"') + "]")
				.andExpect(status().isBadRequest())
				.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.errors", hasItem(expectedError)));
	}

	/**
	 * A request with no events, or more than 1,000, is rejected.
	 */
	@ParameterizedTest
	@ValueSource(ints = {0, 1001})
	void limitsTheNumberOfEvents(int count) throws Exception {
		String event = """
				{"correlationId":1,"action":"BUY","account":"A","security":"S","quantity":1}""";

		send("[" + String.join(",", Collections.nCopies(count, event)) + "]")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors", hasItem("events: size must be between 1 and 1000")));
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			[{"correlationId":                                  | Request body is not a valid list of trade events
			{"correlationId":1}                                 | Request body is not a valid list of trade events
			[{"correlationId":1,"quantity":99999999999999999999}] | Request body is not a valid list of trade events
			""")
	/**
	 * Broken JSON, the wrong JSON shape and a number too large for a long all get the same general message.
	 */
	void rejectsAnUnreadableBody(String body, String detail) throws Exception {
		send(body)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value(detail));
	}

	/** Without a limit while reading, a request like this exhausts the memory. */
	@Test
	void stopsReadingAnOversizedRequest() throws Exception {
		send("[" + String.join(",", Collections.nCopies(100_000, "{}")) + "]")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Request body is not a valid list of trade events"))
				.andExpect(jsonPath("$.errors").doesNotExist());
	}

	/**
	 * An unknown URL gives a 404 problem response.
	 */
	@Test
	void reportsAnUnknownUrl() throws Exception {
		mvc.perform(get("/api/v1/nothing"))
				.andExpect(status().isNotFound())
				.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
	}

	/**
	 * An empty body is rejected with the general message.
	 */
	@Test
	void rejectsAMissingBody() throws Exception {
		send("")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Request body is not a valid list of trade events"));
	}

	/**
	 * A body sent as plain text gives 415.
	 */
	@Test
	void acceptsOnlyJson() throws Exception {
		mvc.perform(post(EVENTS).contentType(MediaType.TEXT_PLAIN).content("hello"))
				.andExpect(status().isUnsupportedMediaType());
	}

	/**
	 * An account or security in the URL that breaks the identifier pattern gives 400.
	 */
	@ParameterizedTest
	@ValueSource(strings = {"/api/v1/positions/_bad/SEC1", "/api/v1/positions/ACC1/_bad"})
	void rejectsABadlyFormedIdentifier(String url) throws Exception {
		mvc.perform(get(url))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.length()").value(1));
	}

	/**
	 * Posts a body to the trade events endpoint as JSON.
	 */
	private ResultActions send(String body) throws Exception {
		return mvc.perform(post(EVENTS).contentType(MediaType.APPLICATION_JSON).content(body));
	}

}
