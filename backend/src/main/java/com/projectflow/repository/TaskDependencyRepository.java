package com.projectflow.repository;

import com.projectflow.entity.TaskDependency;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TaskDependencyRepository extends JpaRepository<TaskDependency, Long> {

    List<TaskDependency> findByPredecessorProjectId(Long projectId);

    boolean existsByPredecessorIdAndSuccessorId(Long predecessorId, Long successorId);
}
