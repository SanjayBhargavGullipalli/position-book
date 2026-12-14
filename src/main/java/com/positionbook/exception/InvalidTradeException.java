package com.positionbook.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** An event that cannot be applied, such as a cancel with no matching trade. */
@ResponseStatus(HttpStatus.BAD_REQUEST)
public class InvalidTradeException extends RuntimeException {

	public InvalidTradeException(String message) {
		super(message);
	}

}
