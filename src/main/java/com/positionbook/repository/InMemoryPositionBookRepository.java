package com.positionbook.repository;

import com.positionbook.model.AppliedEvent;
import com.positionbook.model.Position;
import com.positionbook.model.PositionKey;
import com.positionbook.model.TradeAction;
import com.positionbook.model.TradeEvent;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Keeps all positions and trades in memory, in HashMaps and lists. It is not thread safe on its own:
 * the service takes a lock around every call.
 *
 * @author Sanjay Bhargav Gullipalli
 */
@Repository
public class InMemoryPositionBookRepository implements PositionBookRepository {

	/** Mutable, so that neither adding nor reading copies the whole history. */
	private static final class Ledger {

		private long quantity;
		private final AppendOnlyLog<TradeEvent> events = new AppendOnlyLog<>();

	}

	private final Map<PositionKey, Ledger> ledgers = new HashMap<>();
	private final Map<Long, TradeEvent> trades = new HashMap<>();
	private final Set<Long> cancelledIds = new HashSet<>();
	private long nextOrderNumber = 1;

	/**
	 * Builds the position from its ledger. The events are a snapshot, so the history is not copied.
	 */
	@Override
	public Optional<Position> findPosition(PositionKey key) {
		return Optional.ofNullable(ledgers.get(key))
				.map(ledger -> new Position(key, ledger.quantity, ledger.events.snapshot()));
	}

	/**
	 * Zero for an account and security that never traded.
	 */
	@Override
	public long quantityOf(PositionKey key) {
		Ledger ledger = ledgers.get(key);
		return ledger == null ? 0 : ledger.quantity;
	}

	/**
	 * Looks up a BUY or SELL by its correlation ID.
	 */
	@Override
	public Optional<TradeEvent> findTrade(long correlationId) {
		return Optional.ofNullable(trades.get(correlationId));
	}

	/**
	 * True once a CANCEL with this correlation ID has been saved.
	 */
	@Override
	public boolean isCancelled(long correlationId) {
		return cancelledIds.contains(correlationId);
	}

	/**
	 * The order number the next saved event will get.
	 */
	@Override
	public long nextOrderNumber() {
		return nextOrderNumber;
	}

	/**
	 * Saves the events one by one, in the order given.
	 */
	@Override
	public void save(List<AppliedEvent> events) {
		events.forEach(this::save);
	}

	/**
	 * Remembers the trade or the cancellation, updates the ledger's quantity, appends the event to its
	 * history and moves the order number on.
	 */
	private void save(AppliedEvent applied) {
		TradeEvent event = applied.event();
		if (event.action() == TradeAction.CANCEL) {
			cancelledIds.add(event.correlationId());
		} else {
			trades.put(event.correlationId(), event);
		}
		Ledger ledger = ledgers.computeIfAbsent(event.key(), key -> new Ledger());
		ledger.quantity = applied.quantityAfter();
		ledger.events.add(event);
		nextOrderNumber = event.orderNumber() + 1;
	}

}
