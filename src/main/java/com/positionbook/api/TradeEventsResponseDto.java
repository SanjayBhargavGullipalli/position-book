package com.positionbook.api;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * @author Sanjay Bhargav Gullipalli
 */
@Schema(name = "TradeEventsResponse")
public record TradeEventsResponseDto(

		@Schema(description = "In the order the request first touched them") List<PositionDto> positions) {
}
