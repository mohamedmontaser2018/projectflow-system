package com.projectflow.repository;

import com.projectflow.entity.WbsNode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WbsNodeRepository extends JpaRepository<WbsNode, Long> {
    List<WbsNode> findByProjectId(Long projectId);
}
