package com.positionbook.model;

import java.util.List;
import java.util.Objects;

/**
 * A position at one moment: its current quantity and the events that built it.
 *
 * @param events a read only snapshot. The repository guarantees this, so no copy is made here.
 *
 * @author Sanjay Bhargav Gullipalli
 */
public record Position(PositionKey key, long quantity, List<TradeEvent> events) {

	/**
	 * Rejects a null part, so an incomplete value can never be built.
	 */
	public Position {
		Objects.requireNonNull(key, "key");
		Objects.requireNonNull(events, "events");
	}

}
