package com.projectflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateTaskRequest(
        @NotNull Long projectId,
        Long wbsId,
        @NotBlank String taskName,
        String description,
        Long assignedTo,
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate,
        BigDecimal plannedHours,
        String priority
) {}
