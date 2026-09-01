package com.projectflow.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * One timesheet header per user per calendar day (enforced by a unique(user_id, work_date)
 * DB constraint). {@link com.projectflow.service.TimesheetService} locks this row
 * (SELECT ... FOR UPDATE) before evaluating the daily hour cap, so two concurrent line
 * submissions for the same user/day serialize on this row instead of both succeeding.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "timesheets", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "work_date"}))
public class Timesheet extends BaseAuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "work_date", nullable = false)
    private LocalDate workDate;

    @Column(name = "total_hours", nullable = false, precision = 5, scale = 2)
    private BigDecimal totalHours = BigDecimal.ZERO;

    @Column(nullable = false)
    private boolean submitted = false;

    @OneToMany(mappedBy = "timesheet", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<TimesheetLine> lines = new ArrayList<>();
}
