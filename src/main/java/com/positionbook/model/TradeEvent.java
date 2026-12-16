package com.positionbook.model;

/**
 * An event that has been accepted and stored. It is immutable.
 *
 * @param correlationId the ID the client sent. It is kept as sent, and a CANCEL repeats the ID of the trade it cancels.
 * @param correlationId the ID the client sent. It is kept as sent and never rewritten.
 *
 * @author Sanjay Bhargav Gullipalli
 */
public record TradeEvent(long correlationId, TradeAction action, PositionKey key, long quantity) {

	/**
	 * The effect on the position: negative for a SELL, positive otherwise.
	 */
	public long signedQuantity() {
		return action == TradeAction.SELL ? -quantity : quantity;
	}

}
