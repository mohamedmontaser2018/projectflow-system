package com.projectflow.mapper;

import com.projectflow.dto.TaskResponse;
import com.projectflow.entity.Task;
import org.springframework.stereotype.Component;

@Component
public class TaskMapper {
    public TaskResponse toResponse(Task t) {
        return new TaskResponse(
                t.getId(),
                t.getProject().getId(),
                t.getTaskName(),
                t.getDescription(),
                t.getAssignedTo() != null ? t.getAssignedTo().getId() : null,
                t.getStartDate(),
                t.getEndDate(),
                t.getPlannedHours(),
                t.getActualHours(),
                t.getPercentageComplete(),
                t.getPriority(),
                t.getStatus()
        );
    }
}
