package com.projectflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record CreateProjectRequest(
        @NotBlank String code,
        @NotBlank String name,
        String description,
        @NotNull LocalDate startDate,
        LocalDate endDate
) {}
