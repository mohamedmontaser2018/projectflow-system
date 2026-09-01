package com.projectflow.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record UpdateTaskScheduleRequest(
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate
) {}
