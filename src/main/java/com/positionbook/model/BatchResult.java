package com.positionbook.model;

import java.util.List;

/**
 * @author Sanjay Bhargav Gullipalli
 */
public record BatchResult(List<AppliedEvent> appliedEvents, List<Position> positions) {
}
