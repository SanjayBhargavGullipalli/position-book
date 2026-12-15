package com.positionbook.api;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * A position with the events that make it up.
 *
 * @author Sanjay Bhargav Gullipalli
 */
@Schema(name = "Position")
public record PositionDto(

		@Schema(example = "ACC1") String account,

		@Schema(example = "SEC1") String security,

		@Schema(description = "Negative for a short position", example = "5") long quantity,

		@Schema(description = "In the order they were applied") List<TradeEventDto> events) {
}
