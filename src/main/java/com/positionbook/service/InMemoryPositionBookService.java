package com.positionbook.service;

import com.positionbook.api.generated.PositionDto;
import com.positionbook.api.generated.TradeEventRequestDto;
import org.springframework.stereotype.Service;

import java.util.List;

/** Placeholder so the application can start. The business logic is step 5. */
@Service
public class InMemoryPositionBookService implements PositionBookService {

	@Override
	public void processTradeEvents(List<TradeEventRequestDto> events) {
		throw new UnsupportedOperationException("Not implemented yet");
	}

	@Override
	public PositionDto getPosition(String account, String security) {
		throw new UnsupportedOperationException("Not implemented yet");
	}

}
