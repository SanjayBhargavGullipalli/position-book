package com.positionbook.exception;

/** An event that cannot be applied, such as a cancel with no matching trade. */
public class InvalidTradeException extends RuntimeException {

	public InvalidTradeException(String message) {
		super(message);
	}

}
