package com.projectflow.repository;

import com.projectflow.entity.Timesheet;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface TimesheetRepository extends JpaRepository<Timesheet, Long> {

    Optional<Timesheet> findByUserIdAndWorkDate(Long userId, LocalDate workDate);

    /**
     * Pessimistic row lock used by TimesheetService so two concurrent submissions for the
     * same user/day serialize on this row instead of both reading a stale total and both
     * passing the daily-cap check.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Timesheet t where t.user.id = :userId and t.workDate = :workDate")
    Optional<Timesheet> findByUserIdAndWorkDateForUpdate(Long userId, LocalDate workDate);

    List<Timesheet> findByUserId(Long userId);
}
