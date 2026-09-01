package com.projectflow.dto;

import com.projectflow.service.cpm.DependencyType;
import jakarta.validation.constraints.NotNull;

public record CreateTaskDependencyRequest(
        @NotNull Long predecessorTaskId,
        @NotNull Long successorTaskId,
        @NotNull DependencyType dependencyType,
        Integer lagDays
) {}
