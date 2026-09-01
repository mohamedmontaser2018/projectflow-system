package com.projectflow.service;

import com.projectflow.audit.AuditLogService;
import com.projectflow.dto.CreateProjectRequest;
import com.projectflow.entity.Project;
import com.projectflow.exception.ResourceNotFoundException;
import com.projectflow.repository.ProjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final AuditLogService auditLogService;

    @Transactional
    public Project create(CreateProjectRequest req) {
        Project project = new Project();
        project.setCode(req.code());
        project.setName(req.name());
        project.setDescription(req.description());
        project.setStartDate(req.startDate());
        project.setEndDate(req.endDate());
        project.setStatus("PLANNING");
        project = projectRepository.save(project);
        auditLogService.record("PROJECT", project.getId(), "CREATE", null, project.getName());
        return project;
    }

    public Project getById(Long id) {
        return projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found: " + id));
    }

    public List<Project> listAll() {
        return projectRepository.findAll();
    }
}
