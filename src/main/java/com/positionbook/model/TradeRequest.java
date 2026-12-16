package com.positionbook.model;

/**
 * An event as it arrives, before any rule has run. It has no order number yet, and the quantity may
 * be missing.
 *
 * @param quantity may be null, because a cancel does not need one
 *
 * @author Sanjay Bhargav Gullipalli
 */
public record TradeRequest(long correlationId, TradeAction action, PositionKey key, Long quantity) {
}
