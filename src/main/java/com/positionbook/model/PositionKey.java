package com.positionbook.model;

/**
 * Identifies a position: there is one per account and security. As a record it gets equals and
 * hashCode from both fields, so it works as a HashMap key.
 *
 * @author Sanjay Bhargav Gullipalli
 */
public record PositionKey(String account, String security) {
}
