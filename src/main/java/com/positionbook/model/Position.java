package com.positionbook.model;

import java.util.List;

/**
 * @param events a read only snapshot. The repository guarantees this, so no copy is made here.
 *
 * @author Sanjay Bhargav Gullipalli
 */
public record Position(PositionKey key, long quantity, List<TradeEvent> events) {
}
