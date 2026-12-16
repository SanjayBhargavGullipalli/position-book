package com.positionbook.model;

import java.util.Objects;

/**
 * Identifies a position: there is one per account and security. As a record it gets equals and
 * hashCode from both fields, so it works as a HashMap key.
 *
 * @author Sanjay Bhargav Gullipalli
 */
public record PositionKey(String account, String security) {

	/**
	 * Rejects a null part, so an incomplete value can never be built.
	 */
	public PositionKey {
		Objects.requireNonNull(account, "account");
		Objects.requireNonNull(security, "security");
	}

}
