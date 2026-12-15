package com.positionbook.api;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * Describes the error body (RFC 9457) in the API document. The body itself is built by Spring's
 * {@code ProblemDetail}.
 *
 * @author Sanjay Bhargav Gullipalli
 */
@Schema(name = "Problem")
public record ProblemDto(

		@Schema(example = "Bad Request") String title,

		@Schema(example = "400") int status,

		@Schema(example = "Validation failed") String detail,

		@Schema(description = "Present for validation failures", example = "[\"events[0].action: is not valid\"]")
		List<String> errors) {
}
