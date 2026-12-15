package com.positionbook.service;

import com.positionbook.model.BatchResult;
import com.positionbook.model.Position;
import com.positionbook.model.PositionKey;
import com.positionbook.model.TradeRequest;

import java.util.List;

/**
 * @author Sanjay Bhargav Gullipalli
 */
public interface PositionBookService {

	/** Applies the events in the given order. Either all of them are applied or none. */
	BatchResult processTradeEvents(List<TradeRequest> requests);

	Position getPosition(PositionKey key);

}
