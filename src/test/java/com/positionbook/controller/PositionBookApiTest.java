package com.positionbook.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End to end tests of the two endpoints through the real controller, service and repository.
 * They check the JSON a client sees and the HTTP status of each outcome.
 *
 * @author Sanjay Bhargav Gullipalli
 */
@SpringBootTest
@AutoConfigureMockMvc
class PositionBookApiTest {

	private static final String EVENTS = "/api/v1/trade-events";

	@Autowired
	private MockMvc mvc;

	/**
	 * The fourth sample stream: the response and a later GET both show quantity 5 with three events.
	 */
	@Test
	@DirtiesContext
	void appliesTradeEventsAndReturnsThePosition() throws Exception {
		send("""
				[{"correlationId":21,"action":"BUY","account":"ACC1","security":"SEC1","quantity":100},
				 {"correlationId":21,"action":"CANCEL","account":"ACC1","security":"SEC1"},
				 {"correlationId":22,"action":"BUY","account":"ACC1","security":"SEC1","quantity":5}]""")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.positions.length()").value(1))
				.andExpect(jsonPath("$.positions[0].quantity").value(5))
				.andExpect(jsonPath("$.positions[0].events[1].action").value("CANCEL"))
				.andExpect(jsonPath("$.positions[0].events[*].correlationId").value(contains(21, 21, 22)));

		mvc.perform(get("/api/v1/positions/ACC1/SEC1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.account").value("ACC1"))
				.andExpect(jsonPath("$.security").value("SEC1"))
				.andExpect(jsonPath("$.quantity").value(5))
				.andExpect(jsonPath("$.events.length()").value(3));
	}

	/**
	 * Sending a different trade with a used correlation ID gives 409 and a clear message.
	 */
	@Test
	@DirtiesContext
	void reportsAReusedCorrelationIdAsAConflict() throws Exception {
		String buy = """
				[{"correlationId":1,"action":"BUY","account":"ACC1","security":"SEC1","quantity":1}]""";
		send(buy).andExpect(status().isOk());

		send(buy.replace("\"quantity\":1", "\"quantity\":2"))
				.andExpect(status().isConflict())
				.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.detail").value("Correlation id 1 has already been used by a different trade"));
	}

	/**
	 * Sending the same trade again, as a client does after a lost response, gives 200 and the same
	 * position. The trade is not applied twice.
	 */
	@Test
	@DirtiesContext
	void acceptsAReplayOfASavedTrade() throws Exception {
		String buy = """
				[{"correlationId":1,"action":"BUY","account":"ACC1","security":"SEC1","quantity":7}]""";
		send(buy).andExpect(status().isOk());

		send(buy)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.positions.length()").value(1))
				.andExpect(jsonPath("$.positions[0].quantity").value(7))
				.andExpect(jsonPath("$.positions[0].events.length()").value(1));
	}

	/**
	 * A CANCEL for another account or security than its trade gives 400 and a clear message, and
	 * nothing is applied, not even the valid event before it.
	 */
	@Test
	@DirtiesContext
	void refusesACancelForAnotherPosition() throws Exception {
		send("""
				[{"correlationId":31,"action":"BUY","account":"ACC1","security":"SEC1","quantity":100},
				 {"correlationId":31,"action":"CANCEL","account":"ACC1","security":"OTHER"}]""")
				.andExpect(status().isBadRequest())
				.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.detail").value("Correlation id 31: account and security do not match the trade to cancel"));

		mvc.perform(get("/api/v1/positions/ACC1/SEC1")).andExpect(status().isNotFound());
	}

	/**
	 * Cancelling a correlation ID that was never used gives 400.
	 */
	@Test
	void reportsACancelWithoutATrade() throws Exception {
		send("""
				[{"correlationId":999,"action":"CANCEL","account":"ACC1","security":"SEC1"}]""")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Correlation id 999: there is no trade to cancel"));
	}

	/**
	 * Reading a position that does not exist gives 404 with a problem body.
	 */
	@Test
	void reportsAnUnknownPosition() throws Exception {
		mvc.perform(get("/api/v1/positions/NOBODY/SEC1"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value("No position for account NOBODY and security SEC1"));
	}

	/**
	 * Posts a JSON body to the trade events endpoint.
	 */
	private ResultActions send(String body) throws Exception {
		return mvc.perform(post(EVENTS).contentType(MediaType.APPLICATION_JSON).content(body));
	}

}
