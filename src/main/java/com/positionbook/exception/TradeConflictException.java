package com.positionbook.exception;

/**
 * Thrown when a trade clashes with what is already stored, such as a reused correlation ID or a
 * second cancel. It becomes a 409 response.
 *
 * @author Sanjay Bhargav Gullipalli
 */
public class TradeConflictException extends RuntimeException {

	public TradeConflictException(String message) {
		super(message);
	}

}
