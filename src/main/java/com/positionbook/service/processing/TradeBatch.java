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
 * The staged changes of one request. Nothing is stored until {@link #commit()}, which makes a
 * request all or nothing.
 *
 * @author Sanjay Bhargav Gullipalli
 */
public class TradeBatch {

	private final PositionBookRepository repository;

	private final Map<Long, TradeEvent> stagedTrades = new HashMap<>();
	private final Set<Long> stagedCancellations = new HashSet<>();
	private final Map<PositionKey, Long> stagedQuantities = new HashMap<>();
	private final List<AppliedEvent> stagedEvents = new ArrayList<>();
	private final long firstSequence;

	public TradeBatch(PositionBookRepository repository) {
		this.repository = repository;
		this.firstSequence = repository.nextSequence();
	}

	long nextSequence() {
		return firstSequence + stagedEvents.size();
	}

	Optional<TradeEvent> findTrade(long id) {
		return Optional.ofNullable(stagedTrades.get(id)).or(() -> repository.findTrade(id));
	}

	boolean isCancelled(long id) {
		return stagedCancellations.contains(id) || repository.isCancelled(id);
	}

	void stage(TradeEvent event, long change) {
		long before = stagedQuantities.computeIfAbsent(event.key(), repository::quantityOf);
		long after;
		try {
			after = Math.addExact(before, change);
		} catch (ArithmeticException e) {
			throw new InvalidTradeException(ErrorMessages.QUANTITY_OVERFLOW.formatted(event.correlationId()));
		}
		if (event.action() == TradeAction.CANCEL) {
			stagedCancellations.add(event.correlationId());
		} else {
			stagedTrades.put(event.correlationId(), event);
		}
		stagedQuantities.put(event.key(), after);
		stagedEvents.add(new AppliedEvent(event, after));
	}

	public List<AppliedEvent> commit() {
		repository.save(stagedEvents);
		return List.copyOf(stagedEvents);
	}

}
