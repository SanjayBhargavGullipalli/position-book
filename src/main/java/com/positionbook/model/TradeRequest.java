package com.positionbook.model;

/**
 * @param quantity may be null, because a cancel does not need one
 *
 * @author Sanjay Bhargav Gullipalli
 */
public record TradeRequest(long correlationId, TradeAction action, PositionKey key, Long quantity) {
}
