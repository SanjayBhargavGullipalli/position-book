package com.positionbook.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/**
 * Checks that the domain records refuse null parts, and that a CANCEL's missing quantity is still allowed.
 *
 * @author Sanjay Bhargav Gullipalli
 */
class DomainNullChecksTest {

	private static final PositionKey KEY = new PositionKey("ACC1", "SEC1");
	private static final TradeEvent EVENT = new TradeEvent(1, TradeAction.BUY, KEY, 10);

	/**
	 * A position key needs both an account and a security.
	 */
	@Test
	void positionKeyRejectsNullParts() {
		assertThatNullPointerException().isThrownBy(() -> new PositionKey(null, "SEC1")).withMessage("account");
		assertThatNullPointerException().isThrownBy(() -> new PositionKey("ACC1", null)).withMessage("security");
	}

	/**
	 * A stored event needs an action and a position key.
	 */
	@Test
	void tradeEventRejectsNullParts() {
		assertThatNullPointerException().isThrownBy(() -> new TradeEvent(1, null, KEY, 10)).withMessage("action");
		assertThatNullPointerException().isThrownBy(() -> new TradeEvent(1, TradeAction.BUY, null, 10)).withMessage("key");
	}

	/**
	 * A request needs an action and a key, but its quantity may be null, because a CANCEL has none.
	 */
	@Test
	void tradeRequestRejectsNullPartsButAllowsNoQuantity() {
		assertThatNullPointerException().isThrownBy(() -> new TradeRequest(1, null, KEY, 1L)).withMessage("action");
		assertThatNullPointerException().isThrownBy(() -> new TradeRequest(1, TradeAction.CANCEL, null, null)).withMessage("key");
		assertThat(new TradeRequest(1, TradeAction.CANCEL, KEY, null).quantity()).isNull();
	}

	/**
	 * The result types need all their parts.
	 */
	@Test
	void resultTypesRejectNullParts() {
		assertThatNullPointerException().isThrownBy(() -> new AppliedEvent(null, 0)).withMessage("event");
		assertThatNullPointerException().isThrownBy(() -> new Position(null, 0, List.of())).withMessage("key");
		assertThatNullPointerException().isThrownBy(() -> new Position(KEY, 0, null)).withMessage("events");
		assertThatNullPointerException().isThrownBy(() -> new BatchResult(null, List.of())).withMessage("appliedEvents");
		assertThatNullPointerException().isThrownBy(() -> new BatchResult(List.of(), null)).withMessage("positions");
		assertThat(new AppliedEvent(EVENT, 10).event()).isEqualTo(EVENT);
	}

}
