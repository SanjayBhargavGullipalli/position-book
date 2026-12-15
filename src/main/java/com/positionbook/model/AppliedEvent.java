package com.positionbook.model;

/**
 * @author Sanjay Bhargav Gullipalli
 */
public record AppliedEvent(TradeEvent event, long quantityAfter) {
}
