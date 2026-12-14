package com.positionbook.model;

/**
 * A trade event as received, before any business rule is applied.
 *
 * @param quantity may be null, because a cancel does not need one
 */
public record TradeRequest(long id, TradeAction action, PositionKey key, Long quantity) {
}
