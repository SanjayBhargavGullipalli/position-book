package com.positionbook.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests the edges that are still accepted: the largest request, the longest identifier and every allowed
 * character. These save data, so the application is restarted afterwards for the other tests.
 *
 * @author Sanjay Bhargav Gullipalli
 */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext
class RequestLimitsTest {

	private static final String EVENTS = "/api/v1/trade-events";
	private static final AtomicLong NEXT_ID = new AtomicLong(1);

	@Autowired
	private MockMvc mvc;

	/**
	 * Exactly 5,000 events is the most one request may hold, and all of them are applied.
	 */
	@Test
	void acceptsExactlyTheMaximumNumberOfEvents() throws Exception {
		String events = IntStream.range(0, 5000).mapToObj(i -> buy("MAX", "S"))
				.collect(Collectors.joining(",", "[", "]"));

		send(events)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.positions[0].quantity").value(5000))
				.andExpect(jsonPath("$.positions[0].events.length()").value(5000));
	}

	/**
	 * The most events with the longest identifiers is the biggest request allowed, and it fits the read limits.
	 */
	@Test
	void acceptsTheMaximumNumberOfEventsWithTheLongestIdentifiers() throws Exception {
		String longest = "L".repeat(64);
		String events = IntStream.range(0, 5000).mapToObj(i -> buy(longest, longest))
				.collect(Collectors.joining(",", "[", "]"));

		send(events)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.positions[0].events.length()").value(5000));
	}

	/**
	 * The shortest and the longest identifier, and every kind of allowed character, can be saved and read back.
	 */
	@ParameterizedTest
	@ValueSource(strings = {"A", "9", "A.b_c-d", "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"})
	void acceptsIdentifiersAtTheLimitsAndWithAllowedCharacters(String identifier) throws Exception {
		send("[" + buy(identifier, identifier) + "]")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.positions[0].account").value(identifier));

		mvc.perform(get("/api/v1/positions/" + identifier + "/" + identifier))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.quantity").value(1));
	}

	/**
	 * Clients often send the character set with the content type, and that is fine.
	 */
	@Test
	void acceptsJsonWithACharset() throws Exception {
		mvc.perform(post(EVENTS).contentType("application/json;charset=UTF-8").content("[" + buy("CHARSET", "S") + "]"))
				.andExpect(status().isOk());
	}

	private static String buy(String account, String security) {
		return "{\"correlationId\":" + NEXT_ID.getAndIncrement() + ",\"action\":\"BUY\",\"account\":\"" + account
				+ "\",\"security\":\"" + security + "\",\"quantity\":1}";
	}

	private ResultActions send(String body) throws Exception {
		return mvc.perform(post(EVENTS).contentType(MediaType.APPLICATION_JSON).content(body));
	}

}
