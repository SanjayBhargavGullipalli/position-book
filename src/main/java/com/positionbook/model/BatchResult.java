package com.positionbook.model;

import java.util.List;

/** What one request did: its events, and the touched positions as they were right after it. */
public record BatchResult(List<AppliedEvent> appliedEvents, List<Position> positions) {
}
