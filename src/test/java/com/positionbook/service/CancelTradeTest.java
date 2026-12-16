package com.positionbook.service;

import com.positionbook.exception.InvalidTradeException;
import com.positionbook.exception.TradeConflictException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static com.positionbook.model.TradeAction.BUY;
import static com.positionbook.model.TradeAction.CANCEL;
import static com.positionbook.model.TradeAction.SELL;

/**
 * Tests CANCEL: what it reverses, which fields it uses, and when it is refused.
 *
 * @author Sanjay Bhargav Gullipalli
 */
class CancelTradeTest extends ServiceTestSupport {

	/**
	 * The account and security sent with a CANCEL are ignored. The original trade's position is changed.
	 */
	@Test
	void usesOnlyTheCorrelationId() {
		apply(event(1, BUY, "ACC1", "SEC1", 100));

		apply(event(1, CANCEL, "OTHER", "OTHER", 999));

		assertPosition("ACC1", "SEC1", 0, "1 BUY 100", "1 CANCEL 0");
		assertNoPosition("OTHER", "OTHER");
	}

	/**
	 * Cancelling a SELL puts the quantity back.
	 */
	@Test
	void addsBackASell() {
		apply(event(1, SELL, "ACC1", "SEC1", 40), event(1, CANCEL, "ACC1", "SEC1", 0));

		assertPosition("ACC1", "SEC1", 0, "1 SELL 40", "1 CANCEL 0");
	}

	/**
	 * A CANCEL for an unused correlation ID is refused as invalid.
	 */
	@Test
	void isRejectedWhenThereIsNoSuchTrade() {
		assertThatThrownBy(() -> apply(event(9, CANCEL, "ACC1", "SEC1", 0)))
				.isInstanceOf(InvalidTradeException.class)
				.hasMessageContaining("no trade to cancel");
	}

	/**
	 * A trade cannot be cancelled twice, which is a conflict.
	 */
	@Test
	void isRejectedTheSecondTime() {
		apply(event(1, BUY, "ACC1", "SEC1", 100), event(1, CANCEL, "ACC1", "SEC1", 0));

		assertThatThrownBy(() -> apply(event(1, CANCEL, "ACC1", "SEC1", 0)))
				.isInstanceOf(TradeConflictException.class)
				.hasMessageContaining("already been cancelled");
	}

	/**
	 * The same applies when both cancels are in one request.
	 */
	@Test
	void isRejectedTwiceInTheSameRequest() {
		assertThatThrownBy(() -> apply(event(1, BUY, "ACC1", "SEC1", 100),
				event(1, CANCEL, "ACC1", "SEC1", 0), event(1, CANCEL, "ACC1", "SEC1", 0)))
				.isInstanceOf(TradeConflictException.class);
	}

	/**
	 * After a cancel, the correlation ID still cannot be used for a new trade.
	 */
	@Test
	void doesNotFreeTheCorrelationId() {
		apply(event(1, BUY, "ACC1", "SEC1", 100), event(1, CANCEL, "ACC1", "SEC1", 0));

		assertThatThrownBy(() -> apply(event(1, BUY, "ACC1", "SEC1", 100)))
				.isInstanceOf(TradeConflictException.class);
	}

	/**
	 * Nothing stops a position going below zero, so cancelling a BUY that was partly sold leaves it short.
	 */
	@Test
	void cancellingAPartlySoldBuyGivesAShortPosition() {
		apply(event(1, BUY, "ACC1", "SEC1", 100), event(2, SELL, "ACC1", "SEC1", 60));

		apply(event(1, CANCEL, "ACC1", "SEC1", 0));

		assertPosition("ACC1", "SEC1", -60, "1 BUY 100", "2 SELL 60", "1 CANCEL 0");
	}
}
