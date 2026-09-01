package com.projectflow.service.cpm;

/**
 * The computed CPM schedule for a single task: early/late start/finish offsets (in whole
 * days from the project's day-zero), total float, and whether the task sits on the
 * critical path (total float == 0).
 */
public final class TaskSchedule {

    private final Long taskId;
    private final int earlyStart;
    private final int earlyFinish;
    private final int lateStart;
    private final int lateFinish;
    private final int totalFloat;
    private final boolean critical;

    public TaskSchedule(Long taskId, int earlyStart, int earlyFinish, int lateStart, int lateFinish) {
        this.taskId = taskId;
        this.earlyStart = earlyStart;
        this.earlyFinish = earlyFinish;
        this.lateStart = lateStart;
        this.lateFinish = lateFinish;
        this.totalFloat = lateStart - earlyStart;
        this.critical = this.totalFloat == 0;
    }

    public Long getTaskId() {
        return taskId;
    }

    public int getEarlyStart() {
        return earlyStart;
    }

    public int getEarlyFinish() {
        return earlyFinish;
    }

    public int getLateStart() {
        return lateStart;
    }

    public int getLateFinish() {
        return lateFinish;
    }

    public int getTotalFloat() {
        return totalFloat;
    }

    public boolean isCritical() {
        return critical;
    }

    @Override
    public String toString() {
        return "TaskSchedule{taskId=" + taskId + ", ES=" + earlyStart + ", EF=" + earlyFinish
                + ", LS=" + lateStart + ", LF=" + lateFinish + ", float=" + totalFloat
                + ", critical=" + critical + '}';
    }
}
