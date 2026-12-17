package com.positionbook.model;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Finds trades by correlation ID and remembers which were cancelled. The repository (saved events) and
 * the batch (staged events) both use it, so the rule for what counts as a trade and what counts as a
 * cancellation lives here and nowhere else. It is not thread safe.
 *
 * @author Sanjay Bhargav Gullipalli
 */
public class CorrelationIndex {

	private final Map<Long, TradeEvent> trades = new HashMap<>();
	private final Set<Long> cancelledIds = new HashSet<>();

	/**
	 * Remembers a trade, or the cancellation of one, depending on {@link TradeAction#cancelsTrade()}.
	 */
	public void record(TradeEvent event) {
		if (event.action().cancelsTrade()) {
			cancelledIds.add(event.correlationId());
		} else {
			trades.put(event.correlationId(), event);
		}
	}

	/**
	 * The trade with this correlation ID, whether or not it was cancelled later.
	 */
	public Optional<TradeEvent> findTrade(long correlationId) {
		return Optional.ofNullable(trades.get(correlationId));
	}

	/**
	 * True once a cancellation for this correlation ID has been recorded.
	 */
	public boolean isCancelled(long correlationId) {
		return cancelledIds.contains(correlationId);
	}

}
