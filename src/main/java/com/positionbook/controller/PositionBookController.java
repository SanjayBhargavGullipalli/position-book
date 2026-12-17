package com.positionbook.controller;

import com.positionbook.api.PositionDto;
import com.positionbook.api.ProblemDto;
import com.positionbook.api.TradeEventRequestDto;
import com.positionbook.api.TradeEventsResponseDto;
import com.positionbook.constants.ApiConstants;
import com.positionbook.mapper.PositionBookMapper;
import com.positionbook.model.BatchResult;
import com.positionbook.model.PositionKey;
import com.positionbook.service.PositionBookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * HTTP layer of the API. It validates the request, converts API classes to the domain model through
 * the mapper and hands the work to the service. It holds no business rules.
 *
 * @author Sanjay Bhargav Gullipalli
 */
@RestController
@Tag(name = "Position Book")
@RequestMapping(ApiConstants.BASE_PATH)
public class PositionBookController {

	private final PositionBookService positionBookService;

	private final PositionBookMapper mapper;

	public PositionBookController(PositionBookService positionBookService, PositionBookMapper mapper) {
		this.positionBookService = positionBookService;
		this.mapper = mapper;
	}

	/**
	 * Applies a batch of trade events, all or nothing. The list size and each event are validated
	 * before this method runs, so it only sees well formed input.
	 */
	@Operation(operationId = "processTradeEvents", summary = "Apply a batch of trade events, in order, all or nothing",
			description = "At most 5,000 events, so one request cannot hold the book's lock for long. "
					+ "A BUY or SELL identical to a saved one is a replay: it is accepted and not applied again. "
					+ "The response holds every position the request touched, with its events.")
	@ApiResponse(responseCode = "200", description = "Every event was applied")
	@ApiResponse(responseCode = "400", description = "An event is invalid. Nothing was applied", content = @Content(mediaType = ApiConstants.PROBLEM_JSON, schema = @Schema(implementation = ProblemDto.class)))
	@ApiResponse(responseCode = "409", description = "A correlation ID was already used by a different trade, or a trade was already cancelled. Nothing was applied", content = @Content(mediaType = ApiConstants.PROBLEM_JSON, schema = @Schema(implementation = ProblemDto.class)))
	@ApiResponse(responseCode = "415", description = "The body is not application/json", content = @Content(mediaType = ApiConstants.PROBLEM_JSON, schema = @Schema(implementation = ProblemDto.class)))
	@ApiResponse(responseCode = "500", description = "Unexpected server error", content = @Content(mediaType = ApiConstants.PROBLEM_JSON, schema = @Schema(implementation = ProblemDto.class)))
	@PostMapping(path = ApiConstants.TRADE_EVENTS_PATH, consumes = MediaType.APPLICATION_JSON_VALUE,
			produces = MediaType.APPLICATION_JSON_VALUE)
	public TradeEventsResponseDto processTradeEvents(
			@RequestBody @Size(min = ApiConstants.MIN_EVENTS_PER_REQUEST, max = ApiConstants.MAX_EVENTS_PER_REQUEST) List<@NotNull @Valid TradeEventRequestDto> events) {
		BatchResult result = positionBookService.processTradeEvents(mapper.toRequests(events));
		return mapper.toResponse(result.positions());
	}

	/**
	 * Returns one position with the events behind it. The account and security must match the
	 * identifier pattern, otherwise the request is rejected with 400.
	 */
	@Operation(operationId = "getPosition", summary = "Get the position for an account and security, with its events")
	@ApiResponse(responseCode = "200", description = "The position")
	@ApiResponse(responseCode = "400", description = "The account or security is not valid", content = @Content(mediaType = ApiConstants.PROBLEM_JSON, schema = @Schema(implementation = ProblemDto.class)))
	@ApiResponse(responseCode = "404", description = "No event has been recorded for that account and security", content = @Content(mediaType = ApiConstants.PROBLEM_JSON, schema = @Schema(implementation = ProblemDto.class)))
	@ApiResponse(responseCode = "500", description = "Unexpected server error", content = @Content(mediaType = ApiConstants.PROBLEM_JSON, schema = @Schema(implementation = ProblemDto.class)))
	@GetMapping(path = ApiConstants.POSITION_PATH, produces = MediaType.APPLICATION_JSON_VALUE)
	public PositionDto getPosition(
			@PathVariable @Pattern(regexp = ApiConstants.IDENTIFIER_PATTERN) String account,
			@PathVariable @Pattern(regexp = ApiConstants.IDENTIFIER_PATTERN) String security) {
		return mapper.toDto(positionBookService.getPosition(new PositionKey(account, security)));
	}

}
