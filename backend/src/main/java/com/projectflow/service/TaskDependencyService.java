package com.projectflow.service;

import com.projectflow.audit.AuditLogService;
import com.projectflow.dto.CreateTaskDependencyRequest;
import com.projectflow.entity.Task;
import com.projectflow.entity.TaskDependency;
import com.projectflow.exception.InvalidDependencyException;
import com.projectflow.exception.ResourceNotFoundException;
import com.projectflow.repository.TaskDependencyRepository;
import com.projectflow.repository.TaskRepository;
import com.projectflow.service.cpm.CriticalPathAlgorithm;
import com.projectflow.service.cpm.CyclicDependencyException;
import com.projectflow.service.cpm.DependencyEdge;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Owns write-time validation of the dependency graph. The critical rule: a new dependency
 * that would create a cycle is rejected here, BEFORE anything is persisted — not just
 * later when {@link CriticalPathService} tries to calculate a schedule.
 */
@Service
@RequiredArgsConstructor
public class TaskDependencyService {

    private final TaskRepository taskRepository;
    private final TaskDependencyRepository taskDependencyRepository;
    private final CriticalPathAlgorithm algorithm = new CriticalPathAlgorithm();
    private final AuditLogService auditLogService;
    private final CriticalPathService criticalPathService;

    @Transactional
    public TaskDependency addDependency(CreateTaskDependencyRequest req) {
        if (req.predecessorTaskId().equals(req.successorTaskId())) {
            throw new InvalidDependencyException("A task cannot depend on itself");
        }

        Task predecessor = taskRepository.findById(req.predecessorTaskId())
                .orElseThrow(() -> new ResourceNotFoundException("Predecessor task not found: " + req.predecessorTaskId()));
        Task successor = taskRepository.findById(req.successorTaskId())
                .orElseThrow(() -> new ResourceNotFoundException("Successor task not found: " + req.successorTaskId()));

        if (!predecessor.getProject().getId().equals(successor.getProject().getId())) {
            throw new InvalidDependencyException("Predecessor and successor tasks must belong to the same project");
        }
        Long projectId = predecessor.getProject().getId();

        if (taskDependencyRepository.existsByPredecessorIdAndSuccessorId(predecessor.getId(), successor.getId())) {
            throw new InvalidDependencyException("This dependency already exists");
        }

        List<TaskDependency> existing = taskDependencyRepository.findByPredecessorProjectId(projectId);
        List<DependencyEdge> existingEdges = existing.stream()
                .map(d -> new DependencyEdge(d.getPredecessor().getId(), d.getSuccessor().getId(),
                        d.getDependencyType(), d.getLagDays()))
                .toList();
        Set<Long> allTaskIds = taskRepository.findByProjectId(projectId).stream()
                .map(Task::getId).collect(Collectors.toSet());

        DependencyEdge candidate = new DependencyEdge(predecessor.getId(), successor.getId(),
                req.dependencyType(), req.lagDays() == null ? 0 : req.lagDays());

        if (algorithm.wouldCreateCycle(existingEdges, candidate, allTaskIds)) {
            auditLogService.record("TASK_DEPENDENCY", null, "CREATE_REJECTED_CYCLE",
                    null, candidate.toString());
            throw new CyclicDependencyException(
                    "Adding dependency " + predecessor.getId() + " -> " + successor.getId()
                            + " would create a cycle in the project's dependency graph",
                    List.of(predecessor.getId(), successor.getId()));
        }

        TaskDependency dependency = new TaskDependency();
        dependency.setPredecessor(predecessor);
        dependency.setSuccessor(successor);
        dependency.setDependencyType(req.dependencyType());
        dependency.setLagDays(req.lagDays() == null ? 0 : req.lagDays());
        dependency = taskDependencyRepository.save(dependency);

        auditLogService.record("TASK_DEPENDENCY", dependency.getId(), "CREATE", null, candidate.toString());

        // Keep the persisted schedule fresh: a new edge can shift ES/EF/LS/LF and float
        // project-wide, not just for the two tasks directly involved.
        criticalPathService.recalculate(projectId);

        return dependency;
    }

    @Transactional
    public void deleteDependency(Long dependencyId) {
        TaskDependency dependency = taskDependencyRepository.findById(dependencyId)
                .orElseThrow(() -> new ResourceNotFoundException("Dependency not found: " + dependencyId));
        Long projectId = dependency.getPredecessor().getProject().getId();
        auditLogService.record("TASK_DEPENDENCY", dependencyId, "DELETE", dependency.toString(), null);
        taskDependencyRepository.delete(dependency);
        criticalPathService.recalculate(projectId);
    }
}
