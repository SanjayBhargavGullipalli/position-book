package com.positionbook.exception;

/** An event that clashes with one already applied. */
public class TradeConflictException extends RuntimeException {

	public TradeConflictException(String message) {
		super(message);
	}

}
