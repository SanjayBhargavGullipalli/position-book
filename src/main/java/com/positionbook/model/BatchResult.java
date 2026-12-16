package com.positionbook.model;

import java.util.List;

/**
 * What one request produced: the events applied, in order, and the positions they touched.
 *
 * @author Sanjay Bhargav Gullipalli
 */
public record BatchResult(List<AppliedEvent> appliedEvents, List<Position> positions) {
}
