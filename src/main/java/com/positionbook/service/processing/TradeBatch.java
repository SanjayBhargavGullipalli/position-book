package com.positionbook.service.processing;

import com.positionbook.constants.ErrorMessages;
import com.positionbook.exception.InvalidTradeException;
import com.positionbook.model.AppliedEvent;
import com.positionbook.model.PositionKey;
import com.positionbook.model.TradeAction;
import com.positionbook.model.TradeEvent;
import com.positionbook.repository.PositionBookRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The changes one request would make, on top of what is already stored.
 *
 * <p>Nothing reaches the repository until {@link #commit()}, which is what makes a request all or
 * nothing. Use one instance per request.
 */
public class TradeBatch {

	private final PositionBookRepository repository;

	private final Map<Long, TradeEvent> stagedTrades = new HashMap<>();
	private final Set<Long> stagedCancellations = new HashSet<>();
	private final Map<PositionKey, Long> stagedQuantities = new HashMap<>();
	private final List<AppliedEvent> stagedEvents = new ArrayList<>();

	public TradeBatch(PositionBookRepository repository) {
		this.repository = repository;
	}

	Optional<TradeEvent> findTrade(long id) {
		return Optional.ofNullable(stagedTrades.get(id)).or(() -> repository.findTrade(id));
	}

	boolean isCancelled(long id) {
		return stagedCancellations.contains(id) || repository.isCancelled(id);
	}

	/** Adds an event to the history and moves its position by {@code change}. */
	void stage(TradeEvent event, long change) {
		long before = stagedQuantities.computeIfAbsent(event.key(), repository::quantityOf);
		long after;
		try {
			after = Math.addExact(before, change);
		} catch (ArithmeticException e) {
			throw new InvalidTradeException(ErrorMessages.QUANTITY_OVERFLOW.formatted(event.id()));
		}
		if (event.action() == TradeAction.CANCEL) {
			stagedCancellations.add(event.id());
		} else {
			stagedTrades.put(event.id(), event);
		}
		stagedQuantities.put(event.key(), after);
		stagedEvents.add(new AppliedEvent(event, after));
	}

	public List<AppliedEvent> commit() {
		repository.save(stagedEvents);
		return List.copyOf(stagedEvents);
	}

}
