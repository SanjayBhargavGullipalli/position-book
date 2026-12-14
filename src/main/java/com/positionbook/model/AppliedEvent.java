package com.positionbook.model;

/** An accepted event together with the position quantity it led to. */
public record AppliedEvent(TradeEvent event, long quantityAfter) {
}
