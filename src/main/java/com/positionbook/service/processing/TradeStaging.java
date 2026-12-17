package com.positionbook.service.processing;

import com.positionbook.model.TradeEvent;

import java.util.Optional;

/**
 * What a handler may do with the request it is working on: look up trades, and stage new events.
 * Handlers depend on this interface, not on {@link TradeBatch}, so a test can give them a plain fake.
 *
 * @author Sanjay Bhargav Gullipalli
 */
public interface TradeStaging {

	/**
	 * A trade by correlation ID, from this request or from a saved one.
	 */
	Optional<TradeEvent> findTrade(long id);

	/**
	 * True if the trade was cancelled earlier in this request or in a saved one.
	 */
	boolean isCancelled(long id);

	/**
	 * True if the event is exactly a trade saved by an earlier request, so it changes nothing. A trade
	 * staged in this request is not a replay.
	 */
	boolean replay(TradeEvent event);

	/**
	 * Adds an event and its change to the position quantity. Fails with 400 if the quantity would overflow.
	 */
	void stage(TradeEvent event, long change);

}
