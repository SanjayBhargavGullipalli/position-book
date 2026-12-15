package com.positionbook.service;

import com.positionbook.model.TradeEvent;
import org.junit.jupiter.api.Test;

import static com.positionbook.model.TradeAction.BUY;
import static com.positionbook.model.TradeAction.CANCEL;
import static com.positionbook.model.TradeAction.SELL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * @author Sanjay Bhargav Gullipalli
 */
class EventSequenceTest extends ServiceTestSupport {

	@Test
	void theServerNumbersEventsInTheOrderTheyArrive() {
		apply(event(900, BUY, "ACC1", "SEC1", 10), event(5, BUY, "ACC2", "SEC2", 20));
		apply(event(900, CANCEL, "ACC1", "SEC1", 0), event(7, SELL, "ACC1", "SEC1", 1));

		assertThat(position("ACC1", "SEC1").events()).extracting(TradeEvent::sequence).containsExactly(1L, 3L, 4L);
		assertThat(position("ACC2", "SEC2").events()).extracting(TradeEvent::sequence).containsExactly(2L);
	}

	@Test
	void theCorrelationIdIsKeptAsSent() {
		apply(event(900, BUY, "ACC1", "SEC1", 10), event(5, SELL, "ACC1", "SEC1", 4));

		assertThat(position("ACC1", "SEC1").events()).extracting(TradeEvent::correlationId).containsExactly(900L, 5L);
	}

	@Test
	void aRejectedRequestDoesNotUseUpSequenceNumbers() {
		apply(event(1, BUY, "ACC1", "SEC1", 10));

		assertThatThrownBy(() -> apply(event(2, BUY, "ACC1", "SEC1", 5), event(3, BUY, "ACC1", "SEC1", 0)))
				.isInstanceOf(RuntimeException.class);
		apply(event(4, BUY, "ACC1", "SEC1", 1));

		assertThat(position("ACC1", "SEC1").events()).extracting(TradeEvent::sequence).containsExactly(1L, 2L);
	}

}
