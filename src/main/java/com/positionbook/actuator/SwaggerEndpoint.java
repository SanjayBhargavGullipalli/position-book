package com.positionbook.actuator;

import com.positionbook.constants.ApiConstants;
import org.springframework.boot.actuate.endpoint.annotation.Endpoint;
import org.springframework.boot.actuate.endpoint.annotation.ReadOperation;
import org.springframework.stereotype.Component;

/**
 * Lists the API documentation next to health and metrics, as an HTML page at /actuator/swagger.
 *
 * @author Sanjay Bhargav Gullipalli
 */
@Component
@Endpoint(id = ApiConstants.SWAGGER_ENDPOINT_ID)
public class SwaggerEndpoint {

	private static final String PAGE = """
			<!DOCTYPE html>
			<html lang="en">
			<head>
			<meta charset="UTF-8">
			<title>Position Book API</title>
			<meta http-equiv="refresh" content="0; url=%1$s">
			</head>
			<body>
			<h1>Position Book API</h1>
			<ul>
			<li><a href="%1$s">Swagger UI</a></li>
			<li><a href="%2$s">OpenAPI document (JSON)</a></li>
			</ul>
			</body>
			</html>
			""".formatted(ApiConstants.SWAGGER_UI_PATH, ApiConstants.OPENAPI_DOCUMENT_PATH);

	/**
	 * Returns the HTML page with the links.
	 */
	@ReadOperation(produces = "text/html")
	public String swagger() {
		return PAGE;
	}

}
