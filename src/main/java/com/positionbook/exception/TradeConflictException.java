package com.positionbook.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** An event that clashes with one already applied. */
@ResponseStatus(HttpStatus.CONFLICT)
public class TradeConflictException extends RuntimeException {

	public TradeConflictException(String message) {
		super(message);
	}

}
