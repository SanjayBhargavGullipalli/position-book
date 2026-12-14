package com.positionbook.model;

/** An accepted trade event, as kept in a position's history. */
public record TradeEvent(long id, TradeAction action, PositionKey key, long quantity) {

	/** How much a BUY or SELL changes the position. A cancel carries no quantity of its own. */
	public long signedQuantity() {
		return action == TradeAction.SELL ? -quantity : quantity;
	}

}
