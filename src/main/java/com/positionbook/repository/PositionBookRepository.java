package com.positionbook.repository;

import com.positionbook.model.AppliedEvent;
import com.positionbook.model.Position;
import com.positionbook.model.PositionKey;
import com.positionbook.model.TradeEvent;

import java.util.List;
import java.util.Optional;

/**
 * Storage of the position book.
 *
 * <p>Implementations are not required to be thread safe: the service guards every call.
 */
public interface PositionBookRepository {

	Optional<Position> findPosition(PositionKey key);

	/** The current quantity, or zero if there is no position yet. */
	long quantityOf(PositionKey key);

	/** The BUY or SELL with this ID, whether or not it was cancelled later. */
	Optional<TradeEvent> findTrade(long id);

	boolean isCancelled(long id);

	/** Stores accepted events in order. */
	void save(List<AppliedEvent> events);

}
