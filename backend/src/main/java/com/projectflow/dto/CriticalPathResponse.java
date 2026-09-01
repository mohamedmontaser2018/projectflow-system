package com.projectflow.dto;

import java.util.List;

public record CriticalPathResponse(
        Long projectId,
        int projectDurationDays,
        List<Long> criticalPath,
        List<TaskScheduleResponse> tasks
) {}
