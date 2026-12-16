package com.positionbook.model;

import java.util.Objects;

/**
 * An accepted event together with the position quantity right after it. The response and the audit
 * log both need that number.
 *
 * @author Sanjay Bhargav Gullipalli
 */
public record AppliedEvent(TradeEvent event, long quantityAfter) {

	/**
	 * Rejects a null part, so an incomplete value can never be built.
	 */
	public AppliedEvent {
		Objects.requireNonNull(event, "event");
	}

}
