package com.positionbook.controller;

import com.positionbook.constants.ApiConstants;
import com.positionbook.api.generated.PositionDto;
import com.positionbook.api.generated.TradeEventRequestDto;
import com.positionbook.api.generated.TradeEventsResponseDto;
import com.positionbook.mapper.PositionBookMapper;
import com.positionbook.model.BatchResult;
import com.positionbook.model.PositionKey;
import com.positionbook.service.PositionBookService;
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

/** HTTP layer only: maps URLs, validates input, converts types and delegates to the service. */
@RestController
@RequestMapping(ApiConstants.BASE_PATH)
public class PositionBookController {

	private final PositionBookService positionBookService;

	private final PositionBookMapper mapper;

	public PositionBookController(PositionBookService positionBookService, PositionBookMapper mapper) {
		this.positionBookService = positionBookService;
		this.mapper = mapper;
	}

	@PostMapping(path = ApiConstants.TRADE_EVENTS_PATH, consumes = MediaType.APPLICATION_JSON_VALUE,
			produces = MediaType.APPLICATION_JSON_VALUE)
	public TradeEventsResponseDto processTradeEvents(
			@RequestBody @Size(min = ApiConstants.MIN_EVENTS_PER_REQUEST, max = ApiConstants.MAX_EVENTS_PER_REQUEST) List<@NotNull @Valid TradeEventRequestDto> events) {
		BatchResult result = positionBookService.processTradeEvents(mapper.toRequests(events));
		return mapper.toResponse(result.positions());
	}

	@GetMapping(path = ApiConstants.POSITION_PATH, produces = MediaType.APPLICATION_JSON_VALUE)
	public PositionDto getPosition(
			@PathVariable @Pattern(regexp = ApiConstants.IDENTIFIER_PATTERN) String account,
			@PathVariable @Pattern(regexp = ApiConstants.IDENTIFIER_PATTERN) String security) {
		return mapper.toDto(positionBookService.getPosition(new PositionKey(account, security)));
	}

}
