package com.positionbook.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** No event has been recorded for the account and security. */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class PositionNotFoundException extends RuntimeException {

	public PositionNotFoundException(String message) {
		super(message);
	}

}
