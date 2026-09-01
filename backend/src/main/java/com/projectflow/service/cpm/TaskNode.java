package com.projectflow.service.cpm;

import java.util.Objects;

/**
 * A pure, framework-free representation of a schedulable task for the CPM algorithm.
 * Deliberately holds nothing but an id and a duration so the algorithm can be unit
 * tested without touching Spring, JPA, or a database.
 */
public final class TaskNode {

    private final Long id;
    private final String name;
    private final int durationDays;

    public TaskNode(Long id, String name, int durationDays) {
        if (id == null) {
            throw new IllegalArgumentException("Task id must not be null");
        }
        if (durationDays < 0) {
            throw new IllegalArgumentException("Task duration cannot be negative: " + durationDays);
        }
        this.id = id;
        this.name = name;
        this.durationDays = durationDays;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getDurationDays() {
        return durationDays;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TaskNode)) return false;
        TaskNode taskNode = (TaskNode) o;
        return Objects.equals(id, taskNode.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "TaskNode{id=" + id + ", name='" + name + "', durationDays=" + durationDays + '}';
    }
}
