package com.projectflow.service;

import com.projectflow.audit.AuditLogService;
import com.projectflow.dto.CreateTaskRequest;
import com.projectflow.entity.Project;
import com.projectflow.entity.Task;
import com.projectflow.entity.User;
import com.projectflow.entity.WbsNode;
import com.projectflow.exception.ResourceNotFoundException;
import com.projectflow.repository.ProjectRepository;
import com.projectflow.repository.TaskRepository;
import com.projectflow.repository.UserRepository;
import com.projectflow.repository.WbsNodeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TaskService {

    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final WbsNodeRepository wbsNodeRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    @Transactional
    public Task create(CreateTaskRequest req) {
        com.projectflow.validation.DateRangeValidator.requireEndNotBeforeStart(req.startDate(), req.endDate(), "task");

        Project project = projectRepository.findById(req.projectId())
                .orElseThrow(() -> new ResourceNotFoundException("Project not found: " + req.projectId()));

        Task task = new Task();
        task.setProject(project);
        if (req.wbsId() != null) {
            WbsNode wbs = wbsNodeRepository.findById(req.wbsId())
                    .orElseThrow(() -> new ResourceNotFoundException("WBS node not found: " + req.wbsId()));
            task.setWbs(wbs);
        }
        task.setTaskName(req.taskName());
        task.setDescription(req.description());
        if (req.assignedTo() != null) {
            User assignee = userRepository.findById(req.assignedTo())
                    .orElseThrow(() -> new ResourceNotFoundException("User not found: " + req.assignedTo()));
            task.setAssignedTo(assignee);
        }
        task.setStartDate(req.startDate());
        task.setEndDate(req.endDate());
        task.setPlannedHours(req.plannedHours() == null ? BigDecimal.ZERO : req.plannedHours());
        task.setPriority(req.priority() == null ? "MEDIUM" : req.priority());
        task.setStatus("NOT_STARTED");

        task = taskRepository.save(task);
        auditLogService.record("TASK", task.getId(), "CREATE", null, task.getTaskName());
        return task;
    }

    public Task getById(Long id) {
        return taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found: " + id));
    }

    public List<Task> listByProject(Long projectId) {
        return taskRepository.findByProjectId(projectId);
    }

    /**
     * Changes a task's start/end date (its CPM duration input). Does NOT itself recalculate
     * the schedule — callers (the controller) are expected to invoke
     * {@code CriticalPathService.recalculate} afterward so the persisted ES/EF/LS/LF/float
     * reflect the new duration for every task in the project, not just this one.
     */
    @Transactional
    public Task updateSchedule(Long taskId, java.time.LocalDate startDate, java.time.LocalDate endDate) {
        com.projectflow.validation.DateRangeValidator.requireEndNotBeforeStart(startDate, endDate, "task");
        Task task = getById(taskId);
        String old = "startDate=" + task.getStartDate() + ",endDate=" + task.getEndDate();
        task.setStartDate(startDate);
        task.setEndDate(endDate);
        task = taskRepository.save(task);
        auditLogService.record("TASK", task.getId(), "UPDATE_SCHEDULE", old,
                "startDate=" + startDate + ",endDate=" + endDate);
        return task;
    }

    @Transactional
    public Task updateProgress(Long taskId, int percentageComplete, BigDecimal actualHours) {
        Task task = getById(taskId);
        String old = "percentageComplete=" + task.getPercentageComplete() + ",actualHours=" + task.getActualHours();
        task.setPercentageComplete(percentageComplete);
        if (actualHours != null) {
            task.setActualHours(actualHours);
        }
        if (percentageComplete >= 100) {
            task.setStatus("DONE");
        } else if (percentageComplete > 0) {
            task.setStatus("IN_PROGRESS");
        }
        task = taskRepository.save(task);
        auditLogService.record("TASK", task.getId(), "UPDATE_PROGRESS", old,
                "percentageComplete=" + percentageComplete + ",actualHours=" + task.getActualHours());
        return task;
    }
}
