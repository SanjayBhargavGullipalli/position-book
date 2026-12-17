package com.positionbook.service;

import com.positionbook.exception.InvalidTradeException;
import com.positionbook.exception.TradeConflictException;
import com.positionbook.model.PositionKey;
import com.positionbook.model.TradeAction;
import com.positionbook.model.TradeEvent;
import com.positionbook.model.TradeRequest;
import com.positionbook.service.processing.BuySellHandler;
import com.positionbook.service.processing.CancelHandler;
import com.positionbook.service.processing.TradeStaging;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The handlers run against a plain fake of {@link TradeStaging}: no TradeBatch and no repository.
 *
 * @author Sanjay Bhargav Gullipalli
 */
class HandlerWithFakeStagingTest {

	private static final PositionKey KEY = new PositionKey("ACC1", "AAPL");

	private final FakeStaging staging = new FakeStaging();

	@Test
	void buyIsStagedWithItsSignedQuantity() {
		new BuySellHandler().handle(new TradeRequest(1, TradeAction.SELL, KEY, 7L), staging);

		assertEquals(List.of(-7L), staging.changes);
	}

	@Test
	void buyWithUsedIdIsAConflict() {
		staging.trades.put(1L, new TradeEvent(1, TradeAction.SELL, KEY, 3));

		assertThrows(TradeConflictException.class,
				() -> new BuySellHandler().handle(new TradeRequest(1, TradeAction.BUY, KEY, 3L), staging));
	}

	@Test
	void identicalSavedTradeIsAReplayAndStagesNothing() {
		staging.replays.add(new TradeEvent(1, TradeAction.BUY, KEY, 3));

		new BuySellHandler().handle(new TradeRequest(1, TradeAction.BUY, KEY, 3L), staging);

		assertTrue(staging.changes.isEmpty());
	}

	@Test
	void cancelReversesTheOriginal() {
		staging.trades.put(1L, new TradeEvent(1, TradeAction.BUY, KEY, 5));

		new CancelHandler().handle(new TradeRequest(1, TradeAction.CANCEL, KEY, null), staging);

		assertEquals(List.of(-5L), staging.changes);
	}

	@Test
	void cancelWithoutTradeIsInvalid() {
		assertThrows(InvalidTradeException.class,
				() -> new CancelHandler().handle(new TradeRequest(9, TradeAction.CANCEL, KEY, null), staging));
	}

	@Test
	void secondCancelIsAConflict() {
		staging.trades.put(1L, new TradeEvent(1, TradeAction.BUY, KEY, 5));
		staging.cancelled.add(1L);

		assertThrows(TradeConflictException.class,
				() -> new CancelHandler().handle(new TradeRequest(1, TradeAction.CANCEL, KEY, null), staging));
	}

	private static final class FakeStaging implements TradeStaging {

		final Map<Long, TradeEvent> trades = new HashMap<>();
		final Set<Long> cancelled = new HashSet<>();
		final Set<TradeEvent> replays = new HashSet<>();
		final List<Long> changes = new ArrayList<>();

		@Override
		public Optional<TradeEvent> findTrade(long id) {
			return Optional.ofNullable(trades.get(id));
		}

		@Override
		public boolean isCancelled(long id) {
			return cancelled.contains(id);
		}

		@Override
		public boolean replay(TradeEvent event) {
			return replays.contains(event);
		}

		@Override
		public void stage(TradeEvent event, long change) {
			changes.add(change);
		}

	}

}
