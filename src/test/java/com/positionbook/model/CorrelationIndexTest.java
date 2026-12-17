package com.positionbook.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The one place that decides what counts as a trade and what counts as a cancellation.
 *
 * @author Sanjay Bhargav Gullipalli
 */
class CorrelationIndexTest {

	private static final PositionKey KEY = new PositionKey("ACC1", "AAPL");

	private final CorrelationIndex index = new CorrelationIndex();

	@Test
	void tradeIsFoundAndNotCancelled() {
		TradeEvent buy = new TradeEvent(1, TradeAction.BUY, KEY, 5);
		index.record(buy);

		assertEquals(buy, index.findTrade(1).orElseThrow());
		assertFalse(index.isCancelled(1));
	}

	@Test
	void cancelMarksTheIdAndKeepsTheTrade() {
		index.record(new TradeEvent(1, TradeAction.SELL, KEY, 5));
		index.record(new TradeEvent(1, TradeAction.CANCEL, KEY, 0));

		assertTrue(index.isCancelled(1));
		assertTrue(index.findTrade(1).isPresent());
	}

	@Test
	void cancelAloneIsNotATrade() {
		index.record(new TradeEvent(2, TradeAction.CANCEL, KEY, 0));

		assertTrue(index.findTrade(2).isEmpty());
	}

	@Test
	void onlyCancelCancelsATrade() {
		assertFalse(TradeAction.BUY.cancelsTrade());
		assertFalse(TradeAction.SELL.cancelsTrade());
		assertTrue(TradeAction.CANCEL.cancelsTrade());
	}

}
