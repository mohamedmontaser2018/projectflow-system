package com.projectflow.repository;

import com.projectflow.entity.ProjectCost;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectCostRepository extends JpaRepository<ProjectCost, Long> {
}
