package com.positionbook.model;

import java.util.Objects;

/**
 * An event that has been accepted and stored. It is immutable.
 *
 * @param correlationId the ID the client sent. It is kept as sent and never rewritten. A CANCEL repeats the ID of
 *                      the trade it cancels.
 *
 * @author Sanjay Bhargav Gullipalli
 */
public record TradeEvent(long correlationId, TradeAction action, PositionKey key, long quantity) {

	/**
	 * Rejects a null part, so an incomplete value can never be built.
	 */
	public TradeEvent {
		Objects.requireNonNull(action, "action");
		Objects.requireNonNull(key, "key");
	}

	/**
	 * The effect on the position: negative for a SELL, positive otherwise.
	 */
	public long signedQuantity() {
		return action == TradeAction.SELL ? -quantity : quantity;
	}

}
