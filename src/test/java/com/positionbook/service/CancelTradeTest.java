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
	 * A CANCEL naming another account or security than the trade is refused, and nothing is changed.
	 */
	@Test
	void refusesAnAccountOrSecurityThatDiffersFromTheTrade() {
		apply(event(1, BUY, "ACC1", "SEC1", 100));

		assertThatThrownBy(() -> apply(event(1, CANCEL, "OTHER", "SEC1", 0)))
				.isInstanceOf(InvalidTradeException.class).hasMessageContaining("do not match");
		assertThatThrownBy(() -> apply(event(1, CANCEL, "ACC1", "OTHER", 0)))
				.isInstanceOf(InvalidTradeException.class).hasMessageContaining("do not match");

		assertPosition("ACC1", "SEC1", 100, "1 BUY 100");
		assertNoPosition("OTHER", "SEC1");
	}

	/**
	 * The quantity sent with a CANCEL is ignored. The original trade's position is changed.
	 */
	@Test
	void ignoresTheQuantity() {
		apply(event(1, BUY, "ACC1", "SEC1", 100));

		apply(event(1, CANCEL, "ACC1", "SEC1", 999));

		assertPosition("ACC1", "SEC1", 0, "1 BUY 100", "1 CANCEL 0");
	}

	/**
	 * The account and security are also checked against a trade sent earlier in the same request,
	 * and the whole request is refused.
	 */
	@Test
	void refusesAMismatchedCancelOfATradeInTheSameRequest() {
		assertThatThrownBy(() -> apply(event(1, BUY, "ACC1", "SEC1", 100), event(1, CANCEL, "ACC1", "OTHER", 0)))
				.isInstanceOf(InvalidTradeException.class).hasMessageContaining("do not match");

		assertNoPosition("ACC1", "SEC1");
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
	 * After a cancel, the correlation ID still cannot be used for a different trade.
	 */
	@Test
	void doesNotFreeTheCorrelationId() {
		apply(event(1, BUY, "ACC1", "SEC1", 100), event(1, CANCEL, "ACC1", "SEC1", 0));

		assertThatThrownBy(() -> apply(event(1, BUY, "ACC1", "SEC1", 50)))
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
