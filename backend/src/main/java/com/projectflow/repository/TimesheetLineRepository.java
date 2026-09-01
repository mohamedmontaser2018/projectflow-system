package com.projectflow.repository;

import com.projectflow.entity.TimesheetLine;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TimesheetLineRepository extends JpaRepository<TimesheetLine, Long> {
    List<TimesheetLine> findByTimesheetId(Long timesheetId);
}
