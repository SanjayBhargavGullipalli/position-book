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

	/**
	 * The position for the key with its events, or empty if no event was ever stored for it.
	 */
	Optional<Position> findPosition(PositionKey key);

	/** The current quantity, or zero if there is no position yet. */
	long quantityOf(PositionKey key);

	/** The BUY or SELL with this correlation ID, whether or not it was cancelled later. */
	Optional<TradeEvent> findTrade(long correlationId);

	/**
	 * True if a CANCEL for this correlation ID has been stored.
	 */
	boolean isCancelled(long correlationId);

	/** The order number the next saved event gets. Order numbers start at 1 and have no gaps. */
	long nextOrderNumber();

	/**
	 * Stores the events in order. It is called only after every event passed its checks,
	 * so storing never stops halfway.
	 */
	void save(List<AppliedEvent> events);

}
