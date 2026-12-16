package com.positionbook.model;

import java.util.Objects;

/**
 * An event as it arrives, before any rule has run. The quantity may
 * be missing.
 *
 * @param quantity may be null, because a cancel does not need one
 *
 * @author Sanjay Bhargav Gullipalli
 */
public record TradeRequest(long correlationId, TradeAction action, PositionKey key, Long quantity) {

	/**
	 * Rejects a null part, so an incomplete value can never be built.
	 */
	public TradeRequest {
		Objects.requireNonNull(action, "action");
		Objects.requireNonNull(key, "key");
	}

}
