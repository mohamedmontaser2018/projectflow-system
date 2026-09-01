package com.projectflow.service;

import com.projectflow.audit.AuditLogService;
import com.projectflow.dto.TimesheetLineRequest;
import com.projectflow.entity.Task;
import com.projectflow.entity.Timesheet;
import com.projectflow.entity.TimesheetLine;
import com.projectflow.entity.User;
import com.projectflow.exception.DailyHourCapExceededException;
import com.projectflow.exception.ResourceNotFoundException;
import com.projectflow.repository.TaskRepository;
import com.projectflow.repository.TimesheetLineRepository;
import com.projectflow.repository.TimesheetRepository;
import com.projectflow.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Timesheet submission with a real, concurrency-safe business rule: a user's total hours
 * logged across all tasks for a single day cannot exceed a configurable daily cap.
 *
 * <p>The header row (one {@link Timesheet} per user/day) may not exist yet when the first
 * line of the day is submitted, so a plain {@code SELECT ... FOR UPDATE} on that row can't
 * be used to guard the very first insert. Instead every submission first takes a Postgres
 * session-scoped transaction advisory lock keyed by (userId, workDate)
 * ({@code pg_advisory_xact_lock}), released automatically at transaction end/commit/rollback.
 * That serializes ALL concurrent submissions for the same user+day — including the
 * find-or-create of the header row — so two concurrent requests that would each look valid
 * in isolation cannot both commit and together exceed the cap.</p>
 */
@Service
@RequiredArgsConstructor
public class TimesheetService {

    private final TimesheetRepository timesheetRepository;
    private final TimesheetLineRepository timesheetLineRepository;
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    @PersistenceContext
    private EntityManager entityManager;

    @Value("${projectflow.timesheet.daily-hour-cap}")
    private BigDecimal dailyHourCap;

    @Transactional
    public TimesheetLine submitLine(Long userId, TimesheetLineRequest req) {
        acquireDailyAdvisoryLock(userId, req.workDate());

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        Task task = taskRepository.findById(req.taskId())
                .orElseThrow(() -> new ResourceNotFoundException("Task not found: " + req.taskId()));

        Timesheet timesheet = timesheetRepository.findByUserIdAndWorkDate(userId, req.workDate())
                .orElseGet(() -> {
                    Timesheet t = new Timesheet();
                    t.setUser(user);
                    t.setWorkDate(req.workDate());
                    t.setTotalHours(BigDecimal.ZERO);
                    return timesheetRepository.save(t);
                });

        BigDecimal prospectiveTotal = timesheet.getTotalHours().add(req.hours());
        if (prospectiveTotal.compareTo(dailyHourCap) > 0) {
            auditLogService.record("TIMESHEET", timesheet.getId(), "LINE_REJECTED_CAP",
                    timesheet.getTotalHours().toString(),
                    "attempted +" + req.hours() + " -> " + prospectiveTotal + " (cap=" + dailyHourCap + ")");
            throw new DailyHourCapExceededException(
                    "Logging " + req.hours() + "h for " + req.workDate()
                            + " would bring the user's total to " + prospectiveTotal
                            + "h, exceeding the daily cap of " + dailyHourCap + "h");
        }

        TimesheetLine line = new TimesheetLine();
        line.setTimesheet(timesheet);
        line.setTask(task);
        line.setHours(req.hours());
        line.setNotes(req.notes());
        // Persist the line directly (rather than only via cascade off the parent): when
        // `timesheet` is an already-managed entity, repository.save(timesheet) resolves to
        // entityManager.merge(), which cascades onto a NEW COPY of the child — leaving this
        // `line` reference's generated id null. Saving `line` itself ensures the id we
        // return to the caller is populated.
        line = timesheetLineRepository.save(line);

        timesheet.setTotalHours(prospectiveTotal);
        timesheetRepository.save(timesheet);

        auditLogService.record("TIMESHEET_LINE", null, "CREATE", null,
                "task=" + task.getId() + " hours=" + req.hours() + " newTotal=" + prospectiveTotal);

        return line;
    }

    /**
     * Postgres transaction-scoped advisory lock, keyed deterministically from (userId, date).
     * Automatically released when the current transaction commits or rolls back.
     */
    private void acquireDailyAdvisoryLock(Long userId, LocalDate workDate) {
        long key = userId * 100000L + (workDate.toEpochDay() % 100000L);
        entityManager.createNativeQuery("SELECT pg_advisory_xact_lock(:key)")
                .setParameter("key", key)
                .getSingleResult();
    }
}
