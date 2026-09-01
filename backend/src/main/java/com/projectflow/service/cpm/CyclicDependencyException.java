package com.projectflow.service.cpm;

import java.util.Collections;
import java.util.List;

/**
 * Thrown when a task-dependency graph contains a cycle, either while running the full
 * CPM calculation or while validating a single new dependency edge before it is persisted.
 * A cyclic graph has no valid topological order and therefore no well-defined schedule.
 */
public class CyclicDependencyException extends RuntimeException {

    private final List<Long> involvedTaskIds;

    public CyclicDependencyException(String message, List<Long> involvedTaskIds) {
        super(message);
        this.involvedTaskIds = involvedTaskIds == null ? Collections.emptyList() : List.copyOf(involvedTaskIds);
    }

    public List<Long> getInvolvedTaskIds() {
        return involvedTaskIds;
    }
}
