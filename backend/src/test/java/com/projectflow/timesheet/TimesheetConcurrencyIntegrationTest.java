package com.projectflow.timesheet;

import com.projectflow.integration.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Proves the daily timesheet-hour cap (16h, see application-test.properties) is enforced
 * ATOMICALLY: 10 threads each try to log 2h for the same user on the same day at (almost)
 * the same instant, through the real HTTP API against the real database. 10 x 2h = 20h,
 * which is over the 16h cap, so at least some submissions must be rejected — and critically,
 * the accepted ones must never sum to more than 16h even though each individual 2h request
 * looks valid in isolation. If the guard weren't atomic, a race could let every request read
 * "0h logged so far" and all 10 would commit, giving 20h > cap.
 */
class TimesheetConcurrencyIntegrationTest extends AbstractIntegrationTest {

    @Test
    void concurrentTimesheetSubmissions_neverExceedTheDailyCap() throws InterruptedException {
        String pmToken = loginAndGetToken("pm1", "Manager@123");
        String memberToken = loginAndGetToken("member1", "Member@123");

        Long projectId = createProject(pmToken);
        Long taskId = createTask(pmToken, projectId);

        int threadCount = 10;
        BigDecimal hoursPerRequest = new BigDecimal("2.00");
        String workDate = "2026-03-02";

        ExecutorService pool = Executors.newFixedThreadPool(threadCount);
        CountDownLatch startGate = new CountDownLatch(1);
        CountDownLatch doneGate = new CountDownLatch(threadCount);
        AtomicInteger accepted = new AtomicInteger(0);
        AtomicInteger rejected = new AtomicInteger(0);

        List<Runnable> tasks = IntStream.range(0, threadCount).mapToObj(i -> (Runnable) () -> {
            try {
                startGate.await();
                Map<String, Object> req = new LinkedHashMap<>();
                req.put("taskId", taskId);
                req.put("workDate", workDate);
                req.put("hours", hoursPerRequest);
                req.put("notes", "concurrent-submit-" + i);
                ResponseEntity<Map> response = postAs(memberToken, "/api/timesheets/lines", req, Map.class);
                if (response.getStatusCode() == HttpStatus.CREATED) {
                    accepted.incrementAndGet();
                } else if (response.getStatusCode() == HttpStatus.CONFLICT) {
                    rejected.incrementAndGet();
                } else {
                    throw new IllegalStateException("Unexpected status " + response.getStatusCode() + ": " + response.getBody());
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                doneGate.countDown();
            }
        }).collect(Collectors.toList());

        tasks.forEach(pool::submit);
        startGate.countDown(); // release all threads at (almost) the same instant
        boolean finished = doneGate.await(30, TimeUnit.SECONDS);
        pool.shutdown();

        assertTrue(finished, "all concurrent timesheet submissions should complete within 30s (no deadlock)");
        assertEquals(threadCount, accepted.get() + rejected.get(), "every request must be either accepted or rejected, none lost");

        BigDecimal totalAccepted = hoursPerRequest.multiply(BigDecimal.valueOf(accepted.get()));
        assertTrue(totalAccepted.compareTo(new BigDecimal("16")) <= 0,
                "accepted hours (" + totalAccepted + ") must never exceed the 16h daily cap, even under concurrency");
        assertTrue(rejected.get() > 0,
                "with 10 x 2h = 20h requested against a 16h cap, at least one submission must be rejected");
        // 16h cap / 2h per request = exactly 8 requests should fit.
        assertEquals(8, accepted.get(), "exactly 8 of the 10 concurrent 2h requests should fit under the 16h cap");
    }

    private Long createProject(String token) {
        Map<String, Object> req = new LinkedHashMap<>();
        req.put("code", "TS-CONC-" + System.nanoTime());
        req.put("name", "Timesheet Concurrency Test Project");
        req.put("startDate", "2026-01-01");
        ResponseEntity<Map> response = postAs(token, "/api/projects", req, Map.class);
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        return ((Number) response.getBody().get("id")).longValue();
    }

    private Long createTask(String token, Long projectId) {
        Map<String, Object> req = new LinkedHashMap<>();
        req.put("projectId", projectId);
        req.put("taskName", "Concurrency Test Task");
        req.put("startDate", "2026-03-01");
        req.put("endDate", "2026-03-10");
        req.put("plannedHours", 40);
        ResponseEntity<Map> response = postAs(token, "/api/tasks", req, Map.class);
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        return ((Number) response.getBody().get("taskId")).longValue();
    }
}
