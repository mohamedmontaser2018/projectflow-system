package com.projectflow.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TaskResponse(
        Long taskId,
        Long projectId,
        String taskName,
        String description,
        Long assignedTo,
        LocalDate startDate,
        LocalDate endDate,
        BigDecimal plannedHours,
        BigDecimal actualHours,
        int percentageComplete,
        String priority,
        String status
) {}
