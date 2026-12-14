package com.positionbook.model;

/** A position is identified by trading account and security together. */
public record PositionKey(String account, String security) {
}
