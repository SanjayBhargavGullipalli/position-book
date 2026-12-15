package com.positionbook.model;

/**
 * @param sequence the position of this event in the book, assigned by the server. It is the real key.
 * @param correlationId the ID the client sent. It is kept as sent and never rewritten.
 *
 * @author Sanjay Bhargav Gullipalli
 */
public record TradeEvent(long sequence, long correlationId, TradeAction action, PositionKey key, long quantity) {

	public long signedQuantity() {
		return action == TradeAction.SELL ? -quantity : quantity;
	}

}
