package com.positionbook.exception;

/**
 * Thrown when a trade breaks a rule, such as a quantity below 1 or a cancel of an unknown trade.
 * It becomes a 400 response.
 *
 * @author Sanjay Bhargav Gullipalli
 */
public class InvalidTradeException extends RuntimeException {

	public InvalidTradeException(String message) {
		super(message);
	}

}
