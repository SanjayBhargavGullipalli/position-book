package com.positionbook.controller;

import com.positionbook.api.generated.PositionDto;
import com.positionbook.api.generated.TradeEventRequestDto;
import com.positionbook.service.PositionBookService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** HTTP layer only: maps URLs, validates input and delegates to the service. */
@RestController
@RequestMapping("/api/v1")
public class PositionBookController {

	// Same rule as the Identifier schema in the Swagger file.
	private static final String IDENTIFIER = "^[A-Za-z0-9][A-Za-z0-9._-]{0,63}$";

	private final PositionBookService positionBookService;

	public PositionBookController(PositionBookService positionBookService) {
		this.positionBookService = positionBookService;
	}

	@PostMapping(path = "/trade-events", consumes = MediaType.APPLICATION_JSON_VALUE)
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void processTradeEvents(
			@RequestBody @Size(min = 1, max = 1000) List<@NotNull @Valid TradeEventRequestDto> events) {
		positionBookService.processTradeEvents(events);
	}

	@GetMapping(path = "/positions/{account}/{security}", produces = MediaType.APPLICATION_JSON_VALUE)
	public PositionDto getPosition(
			@PathVariable @Pattern(regexp = IDENTIFIER) String account,
			@PathVariable @Pattern(regexp = IDENTIFIER) String security) {
		return positionBookService.getPosition(account, security);
	}

}
