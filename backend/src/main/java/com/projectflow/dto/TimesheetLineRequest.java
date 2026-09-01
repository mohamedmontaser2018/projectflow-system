package com.projectflow.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TimesheetLineRequest(
        @NotNull Long taskId,
        @NotNull LocalDate workDate,
        @NotNull @DecimalMin("0.25") @DecimalMax("24") BigDecimal hours,
        String notes
) {}
