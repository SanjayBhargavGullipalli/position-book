package com.positionbook.service;

import com.positionbook.exception.InvalidTradeException;
import com.positionbook.exception.TradeConflictException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static com.positionbook.model.TradeAction.BUY;
import static com.positionbook.model.TradeAction.CANCEL;
import static com.positionbook.model.TradeAction.SELL;

/**
 * @author Sanjay Bhargav Gullipalli
 */
class CancelTradeTest extends ServiceTestSupport {

	@Test
	void usesOnlyTheCorrelationId() {
		apply(event(1, BUY, "ACC1", "SEC1", 100));

		apply(event(1, CANCEL, "OTHER", "OTHER", 999));

		assertPosition("ACC1", "SEC1", 0, "1 BUY 100", "1 CANCEL 0");
		assertNoPosition("OTHER", "OTHER");
	}

	@Test
	void addsBackASell() {
		apply(event(1, SELL, "ACC1", "SEC1", 40), event(1, CANCEL, "ACC1", "SEC1", 0));

		assertPosition("ACC1", "SEC1", 0, "1 SELL 40", "1 CANCEL 0");
	}

	@Test
	void isRejectedWhenThereIsNoSuchTrade() {
		assertThatThrownBy(() -> apply(event(9, CANCEL, "ACC1", "SEC1", 0)))
				.isInstanceOf(InvalidTradeException.class)
				.hasMessageContaining("no trade to cancel");
	}

	@Test
	void isRejectedTheSecondTime() {
		apply(event(1, BUY, "ACC1", "SEC1", 100), event(1, CANCEL, "ACC1", "SEC1", 0));

		assertThatThrownBy(() -> apply(event(1, CANCEL, "ACC1", "SEC1", 0)))
				.isInstanceOf(TradeConflictException.class)
				.hasMessageContaining("already been cancelled");
	}

	@Test
	void isRejectedTwiceInTheSameRequest() {
		assertThatThrownBy(() -> apply(event(1, BUY, "ACC1", "SEC1", 100),
				event(1, CANCEL, "ACC1", "SEC1", 0), event(1, CANCEL, "ACC1", "SEC1", 0)))
				.isInstanceOf(TradeConflictException.class);
	}

	@Test
	void doesNotFreeTheCorrelationId() {
		apply(event(1, BUY, "ACC1", "SEC1", 100), event(1, CANCEL, "ACC1", "SEC1", 0));

		assertThatThrownBy(() -> apply(event(1, BUY, "ACC1", "SEC1", 100)))
				.isInstanceOf(TradeConflictException.class);
	}

}
