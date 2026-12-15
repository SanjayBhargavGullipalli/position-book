package com.positionbook.api;

import com.positionbook.constants.ApiConstants;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * One trade event as sent by a client.
 *
 * @author Sanjay Bhargav Gullipalli
 */
@Schema(name = "TradeEventRequest")
public record TradeEventRequestDto(

		@Schema(description = "Chosen by the client and kept as sent. A BUY or SELL needs an unused one. "
				+ "A CANCEL names the BUY or SELL to cancel.", example = "21")
		@NotNull @Min(1) Long correlationId,

		@NotNull ActionDto action,

		@Schema(description = "Case sensitive account identifier", example = "ACC1")
		@NotNull @Pattern(regexp = ApiConstants.IDENTIFIER_PATTERN) String account,

		@Schema(description = "Case sensitive security identifier", example = "SEC1")
		@NotNull @Pattern(regexp = ApiConstants.IDENTIFIER_PATTERN) String security,

		@Schema(description = "Required and 1 or more for BUY and SELL. Optional and ignored for CANCEL.",
				example = "100")
		Long quantity) {
}
