package com.positionbook.model;

import java.util.List;

/** A snapshot of one position: its quantity and the events that produced it. */
public record Position(PositionKey key, long quantity, List<TradeEvent> events) {

	public Position {
		events = List.copyOf(events);
	}

}
