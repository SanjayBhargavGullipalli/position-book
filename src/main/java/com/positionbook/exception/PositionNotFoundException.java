package com.positionbook.exception;

/** No event has been recorded for the account and security. */
public class PositionNotFoundException extends RuntimeException {

	public PositionNotFoundException(String message) {
		super(message);
	}

}
