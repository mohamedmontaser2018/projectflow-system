package com.projectflow.service.cpm;

import java.util.List;
import java.util.Map;

/**
 * The full result of a CPM calculation for a project (or phase): every task's schedule,
 * the total project duration in days, and the ordered critical path (a longest chain of
 * zero-float tasks from a network source to a network sink).
 */
public final class CpmResult {

    private final Map<Long, TaskSchedule> schedules;
    private final List<Long> criticalPath;
    private final int projectDurationDays;

    public CpmResult(Map<Long, TaskSchedule> schedules, List<Long> criticalPath, int projectDurationDays) {
        this.schedules = Map.copyOf(schedules);
        this.criticalPath = List.copyOf(criticalPath);
        this.projectDurationDays = projectDurationDays;
    }

    public Map<Long, TaskSchedule> getSchedules() {
        return schedules;
    }

    public List<Long> getCriticalPath() {
        return criticalPath;
    }

    public int getProjectDurationDays() {
        return projectDurationDays;
    }

    public TaskSchedule get(Long taskId) {
        TaskSchedule s = schedules.get(taskId);
        if (s == null) {
            throw new IllegalArgumentException("No schedule computed for task " + taskId);
        }
        return s;
    }
}
