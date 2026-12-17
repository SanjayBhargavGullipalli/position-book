package com.positionbook.service.processing;

import com.positionbook.constants.ErrorMessages;
import com.positionbook.exception.InvalidTradeException;
import com.positionbook.model.AppliedEvent;
import com.positionbook.model.CorrelationIndex;
import com.positionbook.model.PositionKey;
import com.positionbook.model.TradeEvent;
import com.positionbook.repository.PositionBookRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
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
public class TradeBatch implements TradeStaging {

	private final PositionBookRepository repository;

	private final CorrelationIndex staged = new CorrelationIndex();
	private final Map<PositionKey, Long> stagedQuantities = new HashMap<>();
	private final List<AppliedEvent> stagedEvents = new ArrayList<>();
	private final Set<PositionKey> touchedKeys = new LinkedHashSet<>();

	/**
	 * Starts an empty batch on the repository. The caller must hold the lock while the batch is used.
	 */
	public TradeBatch(PositionBookRepository repository) {
		this.repository = repository;
	}

	/**
	 * A trade by correlation ID. This request's staged trades are checked first, so a CANCEL
	 * can reverse a BUY sent earlier in the same request.
	 */
	@Override
	public Optional<TradeEvent> findTrade(long id) {
		return staged.findTrade(id).or(() -> repository.findTrade(id));
	}

	/**
	 * True if the event is exactly a trade saved by an earlier request. Such a replay changes nothing,
	 * but its position still counts as touched, so the response shows it. A trade staged in this
	 * request is not a replay: the same ID twice in one request is a mistake.
	 */
	@Override
	public boolean replay(TradeEvent event) {
		if (staged.findTrade(event.correlationId()).isPresent()
				|| !repository.findTrade(event.correlationId()).filter(event::equals).isPresent()) {
			return false;
		}
		touchedKeys.add(event.key());
		return true;
	}

	/**
	 * True if the trade was cancelled earlier in this request or in a saved one.
	 */
	@Override
	public boolean isCancelled(long id) {
		return staged.isCancelled(id) || repository.isCancelled(id);
	}

	/**
	 * Adds an event and its change to the position quantity. Fails with 400 if the quantity would overflow.
	 * Only the batch changes here, the repository is untouched.
	 */
	@Override
	public void stage(TradeEvent event, long change) {
		long before = stagedQuantities.computeIfAbsent(event.key(), repository::quantityOf);
		long after;
		try {
			after = Math.addExact(before, change);
		} catch (ArithmeticException e) {
			throw new InvalidTradeException(ErrorMessages.QUANTITY_OVERFLOW.formatted(event.correlationId()));
		}
		staged.record(event);
		stagedQuantities.put(event.key(), after);
		stagedEvents.add(new AppliedEvent(event, after));
		touchedKeys.add(event.key());
	}

	/**
	 * The positions this request touched, in the order they were first touched. This includes the
	 * position of a replayed trade, which has no staged event.
	 */
	public Set<PositionKey> touchedKeys() {
		return Collections.unmodifiableSet(touchedKeys);
	}

	/**
	 * Saves every staged event in one go and returns them. Call it only after every event passed.
	 */
	public List<AppliedEvent> commit() {
		repository.save(stagedEvents);
		return List.copyOf(stagedEvents);
	}

}
