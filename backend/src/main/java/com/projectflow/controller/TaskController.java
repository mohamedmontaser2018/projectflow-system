package com.projectflow.controller;

import com.projectflow.dto.CreateTaskRequest;
import com.projectflow.dto.TaskResponse;
import com.projectflow.dto.UpdateTaskScheduleRequest;
import com.projectflow.entity.Task;
import com.projectflow.mapper.TaskMapper;
import com.projectflow.service.CriticalPathService;
import com.projectflow.service.TaskService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;
    private final TaskMapper taskMapper;
    private final CriticalPathService criticalPathService;

    @GetMapping
    public List<TaskResponse> listByProject(@RequestParam Long projectId) {
        return taskService.listByProject(projectId).stream().map(taskMapper::toResponse).toList();
    }

    @GetMapping("/{id}")
    public TaskResponse getById(@PathVariable Long id) {
        return taskMapper.toResponse(taskService.getById(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('SCHEDULE_EDIT')")
    @ResponseStatus(HttpStatus.CREATED)
    public TaskResponse create(@Valid @RequestBody CreateTaskRequest request) {
        Task task = taskService.create(request);
        return taskMapper.toResponse(task);
    }

    /**
     * Changes a task's start/end date (its duration) and immediately recalculates the
     * project's critical path so every task's ES/EF/LS/LF/float reflects the change.
     */
    @PatchMapping("/{id}/schedule")
    @PreAuthorize("hasAuthority('SCHEDULE_EDIT')")
    public TaskResponse updateSchedule(@PathVariable Long id, @Valid @RequestBody UpdateTaskScheduleRequest request) {
        Task task = taskService.updateSchedule(id, request.startDate(), request.endDate());
        criticalPathService.recalculate(task.getProject().getId());
        return taskMapper.toResponse(taskService.getById(id));
    }

    public record UpdateProgressRequest(@NotNull Integer percentageComplete, BigDecimal actualHours) {}

    @PatchMapping("/{id}/progress")
    public TaskResponse updateProgress(@PathVariable Long id, @Valid @RequestBody UpdateProgressRequest request) {
        Task task = taskService.updateProgress(id, request.percentageComplete(), request.actualHours());
        return taskMapper.toResponse(task);
    }
}
