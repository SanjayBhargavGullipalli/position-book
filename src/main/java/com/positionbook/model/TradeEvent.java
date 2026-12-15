package com.positionbook.model;

/**
 * @author Sanjay Bhargav Gullipalli
 */
public record TradeEvent(long id, TradeAction action, PositionKey key, long quantity) {

	public long signedQuantity() {
		return action == TradeAction.SELL ? -quantity : quantity;
	}

}
