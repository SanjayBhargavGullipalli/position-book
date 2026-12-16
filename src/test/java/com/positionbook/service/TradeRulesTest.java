package com.positionbook.service;

import com.positionbook.exception.InvalidTradeException;
import com.positionbook.exception.TradeConflictException;
import com.positionbook.model.BatchResult;
import com.positionbook.model.Position;
import com.positionbook.model.PositionKey;
import com.positionbook.model.TradeAction;
import com.positionbook.model.TradeRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static com.positionbook.model.TradeAction.BUY;
import static com.positionbook.model.TradeAction.CANCEL;
import static com.positionbook.model.TradeAction.SELL;

/**
 * Tests the business rules for trades: unique IDs, quantity limits, short positions, overflow and the
 * all or nothing behaviour of a request.
 *
 * @author Sanjay Bhargav Gullipalli
 */
class TradeRulesTest extends ServiceTestSupport {

	/**
	 * A second trade with a used correlation ID is a conflict, even for another account.
	 */
	@Test
	void aCorrelationIdCannotBeReused() {
		apply(event(1, BUY, "ACC1", "SEC1", 100));

		assertThatThrownBy(() -> apply(event(1, SELL, "ACC2", "SEC2", 1)))
				.isInstanceOf(TradeConflictException.class)
				.hasMessageContaining("already been used");
	}

	/**
	 * A BUY or SELL without a quantity is refused.
	 */
	@ParameterizedTest
	@EnumSource(value = TradeAction.class, names = {"BUY", "SELL"})
	void buyAndSellNeedAQuantity(TradeAction action) {
		assertQuantityRejected(action, null);
	}

	/**
	 * A BUY or SELL of 0 or a negative quantity is refused.
	 */
	@ParameterizedTest
	@EnumSource(value = TradeAction.class, names = {"BUY", "SELL"})
	void buyAndSellRejectZeroAndNegativeQuantities(TradeAction action) {
		assertQuantityRejected(action, 0L);
		assertQuantityRejected(action, -5L);
	}

	/**
	 * Sends one trade and checks it is refused for its quantity.
	 */
	private void assertQuantityRejected(TradeAction action, Long quantity) {
		TradeRequest request = new TradeRequest(1, action, new PositionKey("ACC1", "SEC1"), quantity);

		assertThatThrownBy(() -> apply(request))
				.isInstanceOf(InvalidTradeException.class)
				.hasMessageContaining("quantity must be 1 or more");
	}

	/**
	 * Selling with nothing held is allowed and gives a negative quantity.
	 */
	@Test
	void sellingMoreThanHeldGivesAShortPosition() {
		apply(event(1, SELL, "ACC1", "SEC1", 30));

		assertPosition("ACC1", "SEC1", -30, "1 SELL 30");
	}

	/**
	 * acc1 is not ACC1, so reading it finds no position.
	 */
	@Test
	void identifiersAreCaseSensitive() {
		apply(event(1, BUY, "ACC1", "SEC1", 1));

		assertNoPosition("acc1", "sec1");
	}

	/**
	 * A quantity that would pass the largest long is refused and the position is unchanged.
	 */
	@Test
	void quantityOverflowIsRejected() {
		apply(event(1, BUY, "ACC1", "SEC1", Long.MAX_VALUE));

		assertThatThrownBy(() -> apply(event(2, BUY, "ACC1", "SEC1", 1)))
				.isInstanceOf(InvalidTradeException.class)
				.hasMessageContaining("overflow");
		assertPosition("ACC1", "SEC1", Long.MAX_VALUE, "1 BUY " + Long.MAX_VALUE);
	}

	/**
	 * If one event is invalid, the valid ones before it are not saved and their IDs stay unused.
	 */
	@Test
	void aRejectedRequestChangesNothing() {
		apply(event(1, BUY, "ACC1", "SEC1", 10));

		assertThatThrownBy(() -> apply(event(1, CANCEL, "ACC1", "SEC1", 0),
				event(2, BUY, "ACC1", "SEC1", 7), event(99, CANCEL, "ACC1", "SEC1", 0)))
				.isInstanceOf(InvalidTradeException.class);

		assertPosition("ACC1", "SEC1", 10, "1 BUY 10");
		// Neither the ID nor the cancellation was kept.
		apply(event(2, BUY, "ACC1", "SEC1", 7), event(1, CANCEL, "ACC1", "SEC1", 0));
		assertPosition("ACC1", "SEC1", 7, "1 BUY 10", "2 BUY 7", "1 CANCEL 0");
	}

	/**
	 * The result lists each touched position once, in the order it was first touched.
	 */
	@Test
	void processingReturnsEveryTouchedPositionInOrder() {
		apply(event(1, BUY, "ACC1", "SEC1", 10));

		BatchResult result = apply(event(2, BUY, "ACC2", "SEC2", 1),
				event(3, BUY, "ACC1", "SEC1", 5), event(4, BUY, "ACC2", "SEC2", 1));

		assertThat(result.positions())
				.extracting(position -> position.key().account(), Position::quantity)
				.containsExactly(tuple("ACC2", 2L), tuple("ACC1", 15L));
	}

	/**
	 * A position read earlier does not change when more trades arrive, and it cannot be edited.
	 */
	@Test
	void aReturnedPositionIsAReadOnlySnapshot() {
		apply(event(1, BUY, "ACC1", "SEC1", 10));
		Position before = position("ACC1", "SEC1");

		apply(event(2, BUY, "ACC1", "SEC1", 5));

		assertThat(before.quantity()).isEqualTo(10);
		assertThat(before.events()).hasSize(1);
		assertThatThrownBy(() -> before.events().clear()).isInstanceOf(UnsupportedOperationException.class);
	}

	/**
	 * Selling is checked for overflow too, in the other direction.
	 */
	@Test
	void sellingBelowTheSmallestQuantityIsRejected() {
		apply(event(1, SELL, "ACC1", "SEC1", Long.MAX_VALUE));

		assertThatThrownBy(() -> apply(event(2, SELL, "ACC1", "SEC1", 2)))
				.isInstanceOf(InvalidTradeException.class)
				.hasMessageContaining("overflow");
		assertPosition("ACC1", "SEC1", -Long.MAX_VALUE, "1 SELL " + Long.MAX_VALUE);
	}

	/**
	 * The correlation ID is a long, so its largest value is a valid ID.
	 */
	@Test
	void theLargestCorrelationIdIsAccepted() {
		apply(event(Long.MAX_VALUE, BUY, "ACC1", "SEC1", 1));

		assertPosition("ACC1", "SEC1", 1, Long.MAX_VALUE + " BUY 1");
	}

	/**
	 * The same ID twice in one request is caught from the staged trades, before anything is saved.
	 */
	@Test
	void aCorrelationIdCannotBeUsedTwiceInTheSameRequest() {
		assertThatThrownBy(() -> apply(event(5, BUY, "ACC1", "SEC1", 10), event(5, SELL, "ACC1", "SEC1", 3)))
				.isInstanceOf(TradeConflictException.class)
				.hasMessageContaining("already been used");

		assertNoPosition("ACC1", "SEC1");
	}

	/**
	 * BUY, SELL and CANCEL together: 100, minus 30, minus the cancelled 100, plus 5.
	 */
	@Test
	void aRequestCanMixAllThreeActions() {
		apply(event(1, BUY, "ACC1", "SEC1", 100), event(2, SELL, "ACC1", "SEC1", 30),
				event(1, CANCEL, "ACC1", "SEC1", 0), event(3, BUY, "ACC1", "SEC1", 5));

		assertPosition("ACC1", "SEC1", -25, "1 BUY 100", "2 SELL 30", "1 CANCEL 0", "3 BUY 5");
	}

	/**
	 * Events are applied in order, so a cancel cannot come before the trade it cancels.
	 */
	@Test
	void aCancelBeforeItsTradeInTheSameRequestIsRejected() {
		assertThatThrownBy(() -> apply(event(1, CANCEL, "ACC1", "SEC1", 0), event(1, BUY, "ACC1", "SEC1", 10)))
				.isInstanceOf(InvalidTradeException.class)
				.hasMessageContaining("no trade to cancel");

		assertNoPosition("ACC1", "SEC1");
	}
}
