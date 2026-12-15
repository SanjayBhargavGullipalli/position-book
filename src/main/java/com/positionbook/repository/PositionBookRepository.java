package com.positionbook.repository;

import com.positionbook.model.AppliedEvent;
import com.positionbook.model.Position;
import com.positionbook.model.PositionKey;
import com.positionbook.model.TradeEvent;

import java.util.List;
import java.util.Optional;

/**
 * Implementations need not be thread safe: the service guards every call.
 *
 * @author Sanjay Bhargav Gullipalli
 */
public interface PositionBookRepository {

	Optional<Position> findPosition(PositionKey key);

	/** The current quantity, or zero if there is no position yet. */
	long quantityOf(PositionKey key);

	/** The BUY or SELL with this correlation ID, whether or not it was cancelled later. */
	Optional<TradeEvent> findTrade(long correlationId);

	boolean isCancelled(long correlationId);

	/** The sequence the next saved event gets. Sequences start at 1 and have no gaps. */
	long nextSequence();

	void save(List<AppliedEvent> events);

}
