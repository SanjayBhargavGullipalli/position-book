package com.positionbook.constants;

/** Messages returned to the caller. Those with {@code %s} are filled in with {@code formatted}. */
public final class ErrorMessages {

	public static final String QUANTITY_TOO_SMALL = "Trade id %s: quantity must be 1 or more";
	public static final String TRADE_ID_ALREADY_USED = "Trade id %s has already been used";
	public static final String NO_TRADE_TO_CANCEL = "Trade id %s: there is no trade to cancel";
	public static final String TRADE_ALREADY_CANCELLED = "Trade id %s has already been cancelled";
	public static final String QUANTITY_OVERFLOW = "Trade id %s: position quantity overflow";
	public static final String POSITION_NOT_FOUND = "No position for account %s and security %s";

	public static final String VALIDATION_FAILED = "Validation failed";
	public static final String INVALID_BODY = "Request body is not a valid list of trade events";
	public static final String UNEXPECTED_ERROR = "An unexpected error occurred";

	/** Given after the path of a field that could not be read. */
	public static final String INVALID_VALUE = "is not valid";

	private ErrorMessages() {
	}

}
