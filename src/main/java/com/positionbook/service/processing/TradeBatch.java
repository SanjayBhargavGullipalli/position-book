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
	private final long firstOrderNumber;

	/**
	 * Starts a batch on the repository. The first order number is read now, so the caller must hold the lock.
	 */
	public TradeBatch(PositionBookRepository repository) {
		this.repository = repository;
		this.firstOrderNumber = repository.nextOrderNumber();
	}

	/**
	 * The order number the next staged event gets: after the saved ones, then one per event staged so far.
	 */
	long nextOrderNumber() {
		return firstOrderNumber + stagedEvents.size();
	}

	/**
	 * A trade by correlation ID. This request's staged trades are checked first, so a CANCEL
	 * can reverse a BUY sent earlier in the same request.
	 */
	Optional<TradeEvent> findTrade(long id) {
		return Optional.ofNullable(stagedTrades.get(id)).or(() -> repository.findTrade(id));
	}

	/**
	 * True if the trade was cancelled earlier in this request or in a saved one.
	 */
	boolean isCancelled(long id) {
		return stagedCancellations.contains(id) || repository.isCancelled(id);
	}

	/**
	 * Adds an event and its change to the position quantity. Fails with 400 if the quantity would overflow.
	 * Only the batch changes here, the repository is untouched.
	 */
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

	/**
	 * Saves every staged event in one go and returns them. Call it only after every event passed.
	 */
	public List<AppliedEvent> commit() {
		repository.save(stagedEvents);
		return List.copyOf(stagedEvents);
	}

}
