package com.positionbook.service;

import com.positionbook.model.TradeEvent;
import org.junit.jupiter.api.Test;

import static com.positionbook.model.TradeAction.BUY;
import static com.positionbook.model.TradeAction.CANCEL;
import static com.positionbook.model.TradeAction.SELL;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests that the ID the client sends is the identity of an event, and that it is kept exactly as sent.
 *
 * @author Sanjay Bhargav Gullipalli
 */
class CorrelationIdTest extends ServiceTestSupport {

	/**
	 * The IDs 900 and 5 are stored as sent. They are not renumbered and need not rise.
	 */
	@Test
	void theCorrelationIdIsKeptAsSent() {
		apply(event(900, BUY, "ACC1", "SEC1", 10), event(5, SELL, "ACC1", "SEC1", 4));

		assertThat(position("ACC1", "SEC1").events()).extracting(TradeEvent::correlationId).containsExactly(900L, 5L);
	}

	/**
	 * A CANCEL repeats the ID of the trade it cancels, so the BUY and its CANCEL share one ID.
	 */
	@Test
	void aCancelRepeatsTheCorrelationIdOfItsTrade() {
		apply(event(900, BUY, "ACC1", "SEC1", 10), event(900, CANCEL, "ACC1", "SEC1", 0));

		assertThat(position("ACC1", "SEC1").events()).extracting(TradeEvent::correlationId).containsExactly(900L, 900L);
		assertThat(position("ACC1", "SEC1").events()).extracting(TradeEvent::action).containsExactly(BUY, CANCEL);
	}

}
