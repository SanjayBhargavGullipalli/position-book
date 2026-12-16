package com.positionbook.exception;

/**
 * Thrown when no position exists for the requested account and security. It becomes a 404 response.
 *
 * @author Sanjay Bhargav Gullipalli
 */
public class PositionNotFoundException extends RuntimeException {

	public PositionNotFoundException(String message) {
		super(message);
	}

}
