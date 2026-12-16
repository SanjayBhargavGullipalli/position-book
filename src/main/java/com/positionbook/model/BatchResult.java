package com.positionbook.model;

import java.util.List;
import java.util.Objects;

/**
 * What one request produced: the events applied, in order, and the positions they touched.
 *
 * @author Sanjay Bhargav Gullipalli
 */
public record BatchResult(List<AppliedEvent> appliedEvents, List<Position> positions) {

	/**
	 * Rejects a null part, so an incomplete value can never be built.
	 */
	public BatchResult {
		Objects.requireNonNull(appliedEvents, "appliedEvents");
		Objects.requireNonNull(positions, "positions");
	}

}
