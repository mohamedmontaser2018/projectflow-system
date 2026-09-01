package com.projectflow.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * The schedulable unit of work. Field names follow the spec exactly (task_id as PK,
 * plus the CPM-computed fields early_start/early_finish/late_start/late_finish/
 * total_float/is_critical which {@code CriticalPathService} refreshes on every
 * recalculation so the latest schedule is queryable without recomputation).
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "tasks")
@AttributeOverride(name = "id", column = @Column(name = "task_id"))
public class Task extends BaseAuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "wbs_id")
    private WbsNode wbs;

    @Column(name = "task_name", nullable = false)
    private String taskName;

    @Column(columnDefinition = "text")
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_to")
    private User assignedTo;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "planned_hours", nullable = false, precision = 9, scale = 2)
    private BigDecimal plannedHours = BigDecimal.ZERO;

    @Column(name = "actual_hours", nullable = false, precision = 9, scale = 2)
    private BigDecimal actualHours = BigDecimal.ZERO;

    @Column(name = "percentage_complete", nullable = false)
    private int percentageComplete = 0;

    @Column(nullable = false, length = 20)
    private String priority = "MEDIUM";

    // ---- CPM-computed fields, refreshed by CriticalPathService.recalculate() ----
    @Column(name = "early_start")
    private Integer earlyStart;

    @Column(name = "early_finish")
    private Integer earlyFinish;

    @Column(name = "late_start")
    private Integer lateStart;

    @Column(name = "late_finish")
    private Integer lateFinish;

    @Column(name = "total_float")
    private Integer totalFloat;

    @Column(name = "is_critical", nullable = false)
    private boolean critical = false;

    /**
     * Whole-day duration derived from start/end date (inclusive), used as the CPM
     * algorithm's task duration. A same-day task has a duration of 1 day (a 0-duration
     * task is treated as a milestone marker).
     */
    @Transient
    public int getDurationDays() {
        if (startDate == null || endDate == null) {
            return 0;
        }
        long days = java.time.temporal.ChronoUnit.DAYS.between(startDate, endDate);
        return (int) Math.max(0, days) + 1;
    }
}
