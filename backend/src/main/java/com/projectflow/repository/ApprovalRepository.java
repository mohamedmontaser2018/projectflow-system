package com.projectflow.repository;

import com.projectflow.entity.Approval;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApprovalRepository extends JpaRepository<Approval, Long> {
    List<Approval> findByApproverIdAndStatus(Long approverId, String status);
}
