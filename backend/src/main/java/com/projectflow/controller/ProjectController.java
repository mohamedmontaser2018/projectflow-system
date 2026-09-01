package com.projectflow.controller;

import com.projectflow.dto.CreateProjectRequest;
import com.projectflow.dto.ProjectResponse;
import com.projectflow.entity.Project;
import com.projectflow.mapper.ProjectMapper;
import com.projectflow.service.ProjectService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
public class ProjectController {

    private final ProjectService projectService;
    private final ProjectMapper projectMapper;

    @GetMapping
    public List<ProjectResponse> listAll() {
        return projectService.listAll().stream().map(projectMapper::toResponse).toList();
    }

    @GetMapping("/{id}")
    public ProjectResponse getById(@PathVariable Long id) {
        return projectMapper.toResponse(projectService.getById(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('PROJECT_MANAGE')")
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectResponse create(@Valid @RequestBody CreateProjectRequest request) {
        Project project = projectService.create(request);
        return projectMapper.toResponse(project);
    }
}
