package com.positionbook.model;

/**
 * The kinds of trade event. BUY adds to a position, SELL takes from it and CANCEL reverses an earlier
 * BUY or SELL.
 *
 * @author Sanjay Bhargav Gullipalli
 */
public enum TradeAction {
	BUY(false), SELL(false), CANCEL(true);

	private final boolean cancelsTrade;

	TradeAction(boolean cancelsTrade) {
		this.cancelsTrade = cancelsTrade;
	}

	/**
	 * True if the action reverses an earlier trade and so repeats its correlation ID. False if it starts
	 * a trade of its own.
	 */
	public boolean cancelsTrade() {
		return cancelsTrade;
	}

}
