package com.positionbook.mapper;

import com.positionbook.api.ActionDto;
import com.positionbook.api.PositionDto;
import com.positionbook.api.TradeEventDto;
import com.positionbook.api.TradeEventRequestDto;
import com.positionbook.api.TradeEventsResponseDto;
import com.positionbook.model.Position;
import com.positionbook.model.PositionKey;
import com.positionbook.model.TradeAction;
import com.positionbook.model.TradeEvent;
import com.positionbook.model.TradeRequest;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * @author Sanjay Bhargav Gullipalli
 */
@Component
public class PositionBookMapper {

	public List<TradeRequest> toRequests(List<TradeEventRequestDto> events) {
		return events.stream().map(this::toRequest).toList();
	}

	public TradeEventsResponseDto toResponse(List<Position> positions) {
		return new TradeEventsResponseDto(new ArrayList<>(positions.stream().map(this::toDto).toList()));
	}

	public PositionDto toDto(Position position) {
		return new PositionDto(position.key().account(), position.key().security(), position.quantity(),
				new ArrayList<>(position.events().stream().map(this::toDto).toList()));
	}

	private TradeRequest toRequest(TradeEventRequestDto event) {
		return new TradeRequest(event.correlationId(), TradeAction.valueOf(event.action().name()),
				new PositionKey(event.account(), event.security()), event.quantity());
	}

	private TradeEventDto toDto(TradeEvent event) {
		return new TradeEventDto(event.sequence(), event.correlationId(), ActionDto.valueOf(event.action().name()), event.key().account(),
				event.key().security(), event.quantity());
	}

}
