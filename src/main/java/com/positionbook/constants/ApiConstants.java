package com.positionbook.constants;

/** Paths and input limits of the REST API. They mirror the Swagger file. */
public final class ApiConstants {

	public static final String BASE_PATH = "/api/v1";
	public static final String TRADE_EVENTS_PATH = "/trade-events";
	public static final String POSITION_PATH = "/positions/{account}/{security}";

	/** Allowed form of an account or security identifier. */
	public static final String IDENTIFIER_PATTERN = "^[A-Za-z0-9][A-Za-z0-9._-]{0,63}$";

	public static final int MIN_EVENTS_PER_REQUEST = 1;
	public static final int MAX_EVENTS_PER_REQUEST = 1000;

	private ApiConstants() {
	}

}
