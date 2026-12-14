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

/** A bug in the service must give a 500 that reveals nothing internal. */
@WebMvcTest(PositionBookController.class)
@Import(PositionBookMapper.class)
class UnexpectedErrorTest {

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private PositionBookService service;

	@Test
	void hidesTheCause() throws Exception {
		when(service.getPosition(new PositionKey("ACC1", "SEC1"))).thenThrow(new IllegalStateException("secret detail"));

		mvc.perform(get("/api/v1/positions/ACC1/SEC1"))
				.andExpect(status().isInternalServerError())
				.andExpect(jsonPath("$.detail").value("An unexpected error occurred"))
				.andExpect(content().string(not(containsString("secret"))));
	}

}
