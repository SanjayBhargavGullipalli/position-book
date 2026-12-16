package com.positionbook.constants;

/**
 * The paths, limits and patterns of the REST API in one place, so the controller, the validation
 * and the API document can never disagree.
 *
 * @author Sanjay Bhargav Gullipalli
 */
public final class ApiConstants {

	public static final String BASE_PATH = "/api/v1";
	public static final String TRADE_EVENTS_PATH = "/trade-events";
	public static final String POSITION_PATH = "/positions/{account}/{security}";

	public static final String SWAGGER_ENDPOINT_ID = "swagger";
	public static final String EVIDENCE_ENDPOINT_ID = "evidence";
	public static final String EVIDENCE_PAGE = "evidence/test-evidence.html";
	public static final String SWAGGER_UI_PATH = "/swagger-ui/index.html";
	public static final String OPENAPI_DOCUMENT_PATH = "/v3/api-docs";

	public static final String PROBLEM_JSON = "application/problem+json";

	public static final String IDENTIFIER_PATTERN = "^[A-Za-z0-9][A-Za-z0-9._-]{0,63}$";

	public static final int MIN_EVENTS_PER_REQUEST = 1;
	public static final int MAX_EVENTS_PER_REQUEST = 5000;

	private ApiConstants() {
	}

}
