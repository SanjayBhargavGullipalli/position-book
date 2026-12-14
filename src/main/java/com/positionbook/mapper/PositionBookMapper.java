package com.positionbook.mapper;

import com.positionbook.api.generated.ActionDto;
import com.positionbook.api.generated.PositionDto;
import com.positionbook.api.generated.TradeEventDto;
import com.positionbook.api.generated.TradeEventRequestDto;
import com.positionbook.api.generated.TradeEventsResponseDto;
import com.positionbook.model.Position;
import com.positionbook.model.PositionKey;
import com.positionbook.model.TradeAction;
import com.positionbook.model.TradeEvent;
import com.positionbook.model.TradeRequest;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/** Translates between the API classes and the domain model, so neither depends on the other. */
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
		return new TradeRequest(event.getId(), TradeAction.valueOf(event.getAction().name()),
				new PositionKey(event.getAccount(), event.getSecurity()), event.getQuantity());
	}

	private TradeEventDto toDto(TradeEvent event) {
		return new TradeEventDto(event.id(), ActionDto.valueOf(event.action().name()), event.key().account(),
				event.key().security(), event.quantity());
	}

}
