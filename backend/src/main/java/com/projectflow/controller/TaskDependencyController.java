package com.projectflow.controller;

import com.projectflow.dto.CreateTaskDependencyRequest;
import com.projectflow.entity.TaskDependency;
import com.projectflow.service.TaskDependencyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/task-dependencies")
@RequiredArgsConstructor
public class TaskDependencyController {

    private final TaskDependencyService taskDependencyService;

    public record DependencyResponse(Long id, Long predecessorTaskId, Long successorTaskId,
                                      String dependencyType, int lagDays) {}

    /**
     * RBAC-gated: only SCHEDULE_EDIT holders (PROJECT_MANAGER/ADMIN by default seed data)
     * may modify the schedule graph. Rejects (409) a dependency that would create a cycle
     * before anything is persisted — see TaskDependencyService.addDependency.
     */
    @PostMapping
    @PreAuthorize("hasAuthority('SCHEDULE_EDIT')")
    @ResponseStatus(HttpStatus.CREATED)
    public DependencyResponse create(@Valid @RequestBody CreateTaskDependencyRequest request) {
        TaskDependency d = taskDependencyService.addDependency(request);
        return toResponse(d);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('SCHEDULE_EDIT')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        taskDependencyService.deleteDependency(id);
    }

    private DependencyResponse toResponse(TaskDependency d) {
        return new DependencyResponse(d.getId(), d.getPredecessor().getId(), d.getSuccessor().getId(),
                d.getDependencyType().name(), d.getLagDays());
    }
}
