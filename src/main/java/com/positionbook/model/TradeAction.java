package com.positionbook.model;

/**
 * The kinds of trade event. BUY adds to a position, SELL takes from it and CANCEL reverses an earlier
 * BUY or SELL.
 *
 * @author Sanjay Bhargav Gullipalli
 */
public enum TradeAction {
	BUY, SELL, CANCEL
}
