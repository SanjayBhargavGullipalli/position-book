package com.positionbook.service;

import com.positionbook.model.BatchResult;
import com.positionbook.model.Position;
import com.positionbook.model.PositionKey;
import com.positionbook.model.TradeRequest;

import java.util.List;

/**
 * The operations of the position book. The controller depends on this interface, not on the
 * implementation, so the implementation can change without touching the controller.
 *
 * @author Sanjay Bhargav Gullipalli
 */
public interface PositionBookService {

	/** Applies the events in the given order. Either all of them are applied or none. */
	BatchResult processTradeEvents(List<TradeRequest> requests);

	/**
	 * The position for the key with every event behind it. Fails with PositionNotFoundException
	 * if no event was ever stored for it.
	 */
	Position getPosition(PositionKey key);

}
