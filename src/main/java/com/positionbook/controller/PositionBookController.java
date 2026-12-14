package com.positionbook.controller;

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
@RequestMapping("/api/v1")
public class PositionBookController {

	// Same rule as the Identifier schema in the Swagger file.
	private static final String IDENTIFIER = "^[A-Za-z0-9][A-Za-z0-9._-]{0,63}$";

	private final PositionBookService positionBookService;

	private final PositionBookMapper mapper;

	public PositionBookController(PositionBookService positionBookService, PositionBookMapper mapper) {
		this.positionBookService = positionBookService;
		this.mapper = mapper;
	}

	@PostMapping(path = "/trade-events", consumes = MediaType.APPLICATION_JSON_VALUE,
			produces = MediaType.APPLICATION_JSON_VALUE)
	public TradeEventsResponseDto processTradeEvents(
			@RequestBody @Size(min = 1, max = 1000) List<@NotNull @Valid TradeEventRequestDto> events) {
		BatchResult result = positionBookService.processTradeEvents(mapper.toRequests(events));
		return mapper.toResponse(result.positions());
	}

	@GetMapping(path = "/positions/{account}/{security}", produces = MediaType.APPLICATION_JSON_VALUE)
	public PositionDto getPosition(
			@PathVariable @Pattern(regexp = IDENTIFIER) String account,
			@PathVariable @Pattern(regexp = IDENTIFIER) String security) {
		return mapper.toDto(positionBookService.getPosition(new PositionKey(account, security)));
	}

}
