package com.positionbook.repository;

import com.positionbook.model.AppliedEvent;
import com.positionbook.model.Position;
import com.positionbook.model.PositionKey;
import com.positionbook.model.TradeAction;
import com.positionbook.model.TradeEvent;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Keeps everything in memory, as the problem statement requires. */
@Repository
public class InMemoryPositionBookRepository implements PositionBookRepository {

	/** Mutable, so that adding an event does not copy the whole history. */
	private static final class Ledger {

		private long quantity;
		private final List<TradeEvent> events = new ArrayList<>();

	}

	private final Map<PositionKey, Ledger> ledgers = new HashMap<>();
	private final Map<Long, TradeEvent> trades = new HashMap<>();
	private final Set<Long> cancelledIds = new HashSet<>();

	@Override
	public Optional<Position> findPosition(PositionKey key) {
		return Optional.ofNullable(ledgers.get(key))
				.map(ledger -> new Position(key, ledger.quantity, ledger.events));
	}

	@Override
	public long quantityOf(PositionKey key) {
		Ledger ledger = ledgers.get(key);
		return ledger == null ? 0 : ledger.quantity;
	}

	@Override
	public Optional<TradeEvent> findTrade(long id) {
		return Optional.ofNullable(trades.get(id));
	}

	@Override
	public boolean isCancelled(long id) {
		return cancelledIds.contains(id);
	}

	@Override
	public void save(List<AppliedEvent> events) {
		events.forEach(this::save);
	}

	private void save(AppliedEvent applied) {
		TradeEvent event = applied.event();
		if (event.action() == TradeAction.CANCEL) {
			cancelledIds.add(event.id());
		} else {
			trades.put(event.id(), event);
		}
		Ledger ledger = ledgers.computeIfAbsent(event.key(), key -> new Ledger());
		ledger.quantity = applied.quantityAfter();
		ledger.events.add(event);
	}

}
