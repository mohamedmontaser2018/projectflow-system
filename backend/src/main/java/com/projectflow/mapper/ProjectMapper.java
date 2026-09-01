package com.projectflow.mapper;

import com.projectflow.dto.ProjectResponse;
import com.projectflow.entity.Project;
import org.springframework.stereotype.Component;

@Component
public class ProjectMapper {
    public ProjectResponse toResponse(Project p) {
        return new ProjectResponse(p.getId(), p.getCode(), p.getName(), p.getDescription(),
                p.getStartDate(), p.getEndDate(), p.getStatus());
    }
}
