package com.projectflow.reporting;

import com.projectflow.entity.Task;
import com.projectflow.repository.TaskRepository;
import com.projectflow.service.CriticalPathService;
import com.projectflow.service.cpm.CpmResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ReportingService {

    private final TaskRepository taskRepository;
    private final CriticalPathService criticalPathService;

    /** Builds a lightweight schedule health summary for a project, driven by the CPM engine. */
    public ProjectScheduleReport buildScheduleReport(Long projectId) {
        CpmResult result = criticalPathService.recalculate(projectId);
        List<Task> tasks = taskRepository.findByProjectId(projectId);
        long criticalCount = tasks.stream().filter(Task::isCritical).count();
        return new ProjectScheduleReport(
                projectId,
                tasks.size(),
                (int) criticalCount,
                result.getProjectDurationDays(),
                result.getCriticalPath()
        );
    }
}
