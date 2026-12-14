package com.positionbook.model;

import java.util.List;

/**
 * A snapshot of one position: its quantity and the events that produced it.
 *
 * @param events read only, and fixed at the time of the snapshot. The repository guarantees this,
 *               so the record does not make a copy of its own.
 */
public record Position(PositionKey key, long quantity, List<TradeEvent> events) {
}
