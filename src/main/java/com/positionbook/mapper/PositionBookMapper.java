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
 * Converts between API classes (what clients see) and the domain model (what the rules use),
 * so neither layer depends on the shape of the other.
 *
 * @author Sanjay Bhargav Gullipalli
 */
@Component
public class PositionBookMapper {

	/**
	 * Converts every event of a request, keeping the order.
	 */
	public List<TradeRequest> toRequests(List<TradeEventRequestDto> events) {
		return events.stream().map(this::toRequest).toList();
	}

	/**
	 * Builds the POST response from the positions the request touched.
	 */
	public TradeEventsResponseDto toResponse(List<Position> positions) {
		return new TradeEventsResponseDto(new ArrayList<>(positions.stream().map(this::toDto).toList()));
	}

	/**
	 * Converts a position and the events behind it into the response form.
	 */
	public PositionDto toDto(Position position) {
		return new PositionDto(position.key().account(), position.key().security(), position.quantity(),
				new ArrayList<>(position.events().stream().map(this::toDto).toList()));
	}

	/**
	 * Converts one API event into a domain request. A missing quantity stays null,
	 * and the handler decides whether that is allowed.
	 */
	private TradeRequest toRequest(TradeEventRequestDto event) {
		return new TradeRequest(event.correlationId(), TradeAction.valueOf(event.action().name()),
				new PositionKey(event.account(), event.security()), event.quantity());
	}

	/**
	 * Converts one stored event into its API form, including the server's order number.
	 */
	private TradeEventDto toDto(TradeEvent event) {
		return new TradeEventDto(event.orderNumber(), event.correlationId(), ActionDto.valueOf(event.action().name()), event.key().account(),
				event.key().security(), event.quantity());
	}

}
