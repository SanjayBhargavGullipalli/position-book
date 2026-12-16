package com.positionbook.controller;

import com.positionbook.mapper.PositionBookMapper;
import com.positionbook.model.PositionKey;
import com.positionbook.service.PositionBookService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests the last resort error handler in isolation, with the service replaced by a mock that fails.
 *
 * @author Sanjay Bhargav Gullipalli
 */
@WebMvcTest(PositionBookController.class)
@Import(PositionBookMapper.class)
class UnexpectedErrorTest {

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private PositionBookService service;

	/**
	 * An unexpected exception gives a 500 with a generic message. The detail of the exception is not sent.
	 */
	@Test
	void hidesTheCause() throws Exception {
		when(service.getPosition(new PositionKey("ACC1", "SEC1"))).thenThrow(new IllegalStateException("secret detail"));

		mvc.perform(get("/api/v1/positions/ACC1/SEC1"))
				.andExpect(status().isInternalServerError())
				.andExpect(jsonPath("$.detail").value("An unexpected error occurred"))
				.andExpect(content().string(not(containsString("secret"))));
	}

}
