package com.projectflow.service.cpm;

import java.util.Objects;

/**
 * A directed dependency between two tasks: {@code predecessorId -> successorId} of a
 * given {@link DependencyType}, with an optional lag in days (a negative value is a lead).
 */
public final class DependencyEdge {

    private final Long predecessorId;
    private final Long successorId;
    private final DependencyType type;
    private final int lagDays;

    public DependencyEdge(Long predecessorId, Long successorId, DependencyType type, int lagDays) {
        if (predecessorId == null || successorId == null) {
            throw new IllegalArgumentException("predecessorId and successorId must not be null");
        }
        if (predecessorId.equals(successorId)) {
            throw new IllegalArgumentException("A task cannot depend on itself: " + predecessorId);
        }
        this.predecessorId = predecessorId;
        this.successorId = successorId;
        this.type = Objects.requireNonNull(type, "type");
        this.lagDays = lagDays;
    }

    public Long getPredecessorId() {
        return predecessorId;
    }

    public Long getSuccessorId() {
        return successorId;
    }

    public DependencyType getType() {
        return type;
    }

    public int getLagDays() {
        return lagDays;
    }

    @Override
    public String toString() {
        return predecessorId + " -" + type + "(" + lagDays + ")-> " + successorId;
    }
}
