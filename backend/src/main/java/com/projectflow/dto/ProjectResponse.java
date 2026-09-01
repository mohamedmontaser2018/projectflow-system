package com.projectflow.dto;

import java.time.LocalDate;

public record ProjectResponse(
        Long id,
        String code,
        String name,
        String description,
        LocalDate startDate,
        LocalDate endDate,
        String status
) {}
