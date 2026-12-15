package com.positionbook.api;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * One event in a position's history, as returned to a client.
 *
 * @author Sanjay Bhargav Gullipalli
 */
@Schema(name = "TradeEvent")
public record TradeEventDto(

		@Schema(description = "Assigned by the server. The order of events in the book.", example = "1")
		long sequence,

		@Schema(description = "The ID the client sent, kept as sent", example = "21")
		long correlationId,

		ActionDto action,

		@Schema(example = "ACC1") String account,

		@Schema(example = "SEC1") String security,

		@Schema(description = "0 for CANCEL", example = "100") long quantity) {
}
