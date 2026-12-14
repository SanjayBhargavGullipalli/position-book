package com.positionbook.service;

import com.positionbook.model.BatchResult;
import com.positionbook.model.Position;
import com.positionbook.model.PositionKey;
import com.positionbook.model.TradeRequest;

import java.util.List;

/** What the position book can do, independent of HTTP. */
public interface PositionBookService {

	/** Applies the events in the given order. Either all of them are applied or none. */
	BatchResult processTradeEvents(List<TradeRequest> requests);

	/** Returns the current quantity and event history for one account and security. */
	Position getPosition(PositionKey key);

}
