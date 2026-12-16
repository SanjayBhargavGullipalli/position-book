package com.positionbook.model;

/**
 * An accepted event together with the position quantity right after it. The response and the audit
 * log both need that number.
 *
 * @author Sanjay Bhargav Gullipalli
 */
public record AppliedEvent(TradeEvent event, long quantityAfter) {
}
