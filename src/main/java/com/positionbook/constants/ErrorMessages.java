package com.positionbook.constants;

/**
 * Every message that clients and logs can see. Placeholders are filled with String.formatted,
 * so a message can change without touching the rules that use it.
 *
 * @author Sanjay Bhargav Gullipalli
 */
public final class ErrorMessages {

	public static final String QUANTITY_TOO_SMALL = "Correlation id %s: quantity must be 1 or more";
	public static final String CORRELATION_ID_ALREADY_USED = "Correlation id %s has already been used by a different trade";
	public static final String CANCEL_KEY_MISMATCH = "Correlation id %s: account and security do not match the trade to cancel";
	public static final String NO_TRADE_TO_CANCEL = "Correlation id %s: there is no trade to cancel";
	public static final String TRADE_ALREADY_CANCELLED = "Correlation id %s has already been cancelled";
	public static final String QUANTITY_OVERFLOW = "Correlation id %s: position quantity overflow";
	public static final String POSITION_NOT_FOUND = "No position for account %s and security %s";

	public static final String VALIDATION_FAILED = "Validation failed";
	public static final String INVALID_BODY = "Request body is not a valid list of trade events";
	public static final String UNEXPECTED_ERROR = "An unexpected error occurred";

	public static final String INVALID_VALUE = "is not valid";

	private ErrorMessages() {
	}

}
