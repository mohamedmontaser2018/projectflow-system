package com.projectflow.controller;

import com.projectflow.dto.CriticalPathResponse;
import com.projectflow.dto.TaskScheduleResponse;
import com.projectflow.entity.Task;
import com.projectflow.repository.TaskRepository;
import com.projectflow.service.CriticalPathService;
import com.projectflow.service.cpm.CpmResult;
import com.projectflow.service.cpm.TaskSchedule;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * The centerpiece endpoint: runs the real CPM forward/backward pass for a project and
 * returns every task's ES/EF/LS/LF/total float plus the ordered critical path.
 */
@RestController
@RequestMapping("/api/projects/{projectId}/critical-path")
@RequiredArgsConstructor
public class CriticalPathController {

    private final CriticalPathService criticalPathService;
    private final TaskRepository taskRepository;

    @PostMapping
    @PreAuthorize("hasAuthority('SCHEDULE_EDIT')")
    public CriticalPathResponse recalculate(@PathVariable Long projectId) {
        CpmResult result = criticalPathService.recalculate(projectId);
        return toResponse(projectId, result);
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SCHEDULE_VIEW')")
    public CriticalPathResponse getLatest(@PathVariable Long projectId) {
        // Recompute on read too: the algorithm is fast (pure in-memory graph traversal),
        // and this guarantees the response is never stale relative to the current tasks.
        CpmResult result = criticalPathService.recalculate(projectId);
        return toResponse(projectId, result);
    }

    private CriticalPathResponse toResponse(Long projectId, CpmResult result) {
        Map<Long, Task> tasksById = taskRepository.findByProjectId(projectId).stream()
                .collect(Collectors.toMap(Task::getId, t -> t));

        List<TaskScheduleResponse> tasks = result.getSchedules().values().stream()
                .map(s -> toTaskScheduleResponse(s, tasksById.get(s.getTaskId())))
                .toList();

        return new CriticalPathResponse(projectId, result.getProjectDurationDays(), result.getCriticalPath(), tasks);
    }

    private TaskScheduleResponse toTaskScheduleResponse(TaskSchedule s, Task task) {
        return new TaskScheduleResponse(
                s.getTaskId(),
                task != null ? task.getTaskName() : null,
                s.getEarlyStart(), s.getEarlyFinish(), s.getLateStart(), s.getLateFinish(),
                s.getTotalFloat(), s.isCritical()
        );
    }
}
