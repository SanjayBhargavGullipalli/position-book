package com.positionbook.service;

import com.positionbook.repository.InMemoryPositionBookRepository;
import com.positionbook.service.processing.BuySellHandler;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests the start-up check that every trade action has a handler.
 *
 * @author Sanjay Bhargav Gullipalli
 */
class HandlerRegistrationTest {

	/**
	 * Creating the service without a CANCEL handler fails at once.
	 */
	@Test
	void startupFailsWhenAnActionHasNoHandler() {
		assertThatThrownBy(() -> new PositionBookServiceImpl(new InMemoryPositionBookRepository(),
				List.of(new BuySellHandler()), new TradeAuditLogger()))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("Every trade action needs a handler");
	}

}
