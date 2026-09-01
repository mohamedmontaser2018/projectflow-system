package com.projectflow.dto;

public record TaskScheduleResponse(
        Long taskId,
        String taskName,
        int earlyStart,
        int earlyFinish,
        int lateStart,
        int lateFinish,
        int totalFloat,
        boolean critical
) {}
