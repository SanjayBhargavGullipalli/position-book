package com.positionbook.model;

/**
 * An event that has been accepted and stored. It is immutable and carries the sequence the server gave it.
 *
 * @param sequence the position of this event in the book, assigned by the server. It is the real key.
 * @param correlationId the ID the client sent. It is kept as sent and never rewritten.
 *
 * @author Sanjay Bhargav Gullipalli
 */
public record TradeEvent(long sequence, long correlationId, TradeAction action, PositionKey key, long quantity) {

	/**
	 * The effect on the position: negative for a SELL, positive otherwise.
	 */
	public long signedQuantity() {
		return action == TradeAction.SELL ? -quantity : quantity;
	}

}
