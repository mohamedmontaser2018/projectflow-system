package com.projectflow.reporting;

import java.util.List;

public record ProjectScheduleReport(
        Long projectId,
        int totalTasks,
        int criticalTaskCount,
        int projectDurationDays,
        List<Long> criticalPath
) {}
