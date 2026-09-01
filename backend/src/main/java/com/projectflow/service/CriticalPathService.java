package com.projectflow.service;

import com.projectflow.audit.AuditLogService;
import com.projectflow.entity.Task;
import com.projectflow.entity.TaskDependency;
import com.projectflow.exception.ResourceNotFoundException;
import com.projectflow.integration.ExternalWebhookNotifier;
import com.projectflow.repository.TaskDependencyRepository;
import com.projectflow.repository.TaskRepository;
import com.projectflow.service.cpm.CpmResult;
import com.projectflow.service.cpm.CriticalPathAlgorithm;
import com.projectflow.service.cpm.DependencyEdge;
import com.projectflow.service.cpm.TaskNode;
import com.projectflow.service.cpm.TaskSchedule;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * The Spring-managed adapter around the pure {@link CriticalPathAlgorithm}: loads a
 * project's tasks and dependencies out of Postgres, runs the forward/backward pass, then
 * writes the resulting ES/EF/LS/LF/float/critical flag back onto each {@link Task} row so
 * the latest schedule is queryable without recomputation.
 */
@Service
@RequiredArgsConstructor
public class CriticalPathService {

    private final TaskRepository taskRepository;
    private final TaskDependencyRepository taskDependencyRepository;
    private final CriticalPathAlgorithm algorithm = new CriticalPathAlgorithm();
    private final AuditLogService auditLogService;
    private final ExternalWebhookNotifier webhookNotifier;

    @Transactional
    public CpmResult recalculate(Long projectId) {
        List<Task> tasks = taskRepository.findByProjectId(projectId);
        if (tasks.isEmpty()) {
            throw new ResourceNotFoundException("Project " + projectId + " has no tasks to schedule");
        }
        List<TaskDependency> dependencies = taskDependencyRepository.findByPredecessorProjectId(projectId);

        List<TaskNode> nodes = tasks.stream()
                .map(t -> new TaskNode(t.getId(), t.getTaskName(), t.getDurationDays()))
                .toList();
        List<DependencyEdge> edges = dependencies.stream()
                .map(d -> new DependencyEdge(d.getPredecessor().getId(), d.getSuccessor().getId(),
                        d.getDependencyType(), d.getLagDays()))
                .toList();

        CpmResult result = algorithm.calculate(nodes, edges, null);

        for (Task task : tasks) {
            TaskSchedule schedule = result.get(task.getId());
            task.setEarlyStart(schedule.getEarlyStart());
            task.setEarlyFinish(schedule.getEarlyFinish());
            task.setLateStart(schedule.getLateStart());
            task.setLateFinish(schedule.getLateFinish());
            task.setTotalFloat(schedule.getTotalFloat());
            task.setCritical(schedule.isCritical());
        }
        taskRepository.saveAll(tasks);

        auditLogService.record("PROJECT_SCHEDULE", projectId, "CPM_RECALCULATE", null,
                "durationDays=" + result.getProjectDurationDays() + ", criticalPath=" + result.getCriticalPath());
        webhookNotifier.notifyCriticalPathChanged(projectId, result.getProjectDurationDays());

        return result;
    }
}
