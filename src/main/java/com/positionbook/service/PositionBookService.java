package com.positionbook.service;

import com.positionbook.api.generated.PositionDto;
import com.positionbook.api.generated.TradeEventRequestDto;
import com.positionbook.api.generated.TradeEventsResponseDto;

import java.util.List;

/** What the position book can do, independent of HTTP. */
public interface PositionBookService {

	/** Applies the events in the given order. Either all of them are applied or none. */
	TradeEventsResponseDto processTradeEvents(List<TradeEventRequestDto> events);

	/** Returns the current quantity and event history for one account and security. */
	PositionDto getPosition(String account, String security);

}
