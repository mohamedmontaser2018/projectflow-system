package com.projectflow.integration;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Real end-to-end tests against the running Spring Boot app and a real Postgres database:
 * building a diamond-shaped dependency network through the actual REST API, reading back
 * the computed critical path, rejecting a cycle-forming edit, RBAC-gating schedule edits,
 * and verifying a duration change on a critical-path task shifts float project-wide.
 */
class CriticalPathIntegrationTest extends AbstractIntegrationTest {

    private static final String PM_USER = "pm1";
    private static final String PM_PASSWORD = "Manager@123";
    private static final String MEMBER_USER = "member1";
    private static final String MEMBER_PASSWORD = "Member@123";

    @Test
    void diamondNetwork_criticalPathIsComputedCorrectly_andCycleIsRejected() {
        String pmToken = loginAndGetToken(PM_USER, PM_PASSWORD);

        Long projectId = createProject(pmToken, "CPM-DIAMOND");
        Long a = createTask(pmToken, projectId, "A", "2026-01-01", "2026-01-02"); // duration 2
        Long b = createTask(pmToken, projectId, "B", "2026-01-01", "2026-01-05"); // duration 5
        Long c = createTask(pmToken, projectId, "C", "2026-01-01", "2026-01-02"); // duration 2
        Long d = createTask(pmToken, projectId, "D", "2026-01-01", "2026-01-03"); // duration 3

        createDependency(pmToken, a, b, "FS", 0);
        createDependency(pmToken, a, c, "FS", 0);
        createDependency(pmToken, b, d, "FS", 0);
        createDependency(pmToken, c, d, "FS", 0);

        ResponseEntity<Map> cpResponse = getAs(pmToken, "/api/projects/" + projectId + "/critical-path", Map.class);
        assertEquals(HttpStatus.OK, cpResponse.getStatusCode());
        Map<String, Object> body = cpResponse.getBody();
        assertEquals(10, ((Number) body.get("projectDurationDays")).intValue());

        List<Number> criticalPath = (List<Number>) body.get("criticalPath");
        List<Long> criticalPathIds = criticalPath.stream().map(Number::longValue).toList();
        assertEquals(List.of(a, b, d), criticalPathIds, "critical path should run through the longer B branch");

        // Attempting to create a dependency D -> A would close a loop (A already reaches D
        // via B and C) — must be rejected with 409, at write-time, before persisting.
        ResponseEntity<Map> cyclicResponse = postAs(pmToken, "/api/task-dependencies",
                dependencyBody(d, a, "FS", 0), Map.class);
        assertEquals(HttpStatus.CONFLICT, cyclicResponse.getStatusCode());
        assertTrue(((String) cyclicResponse.getBody().get("message")).toLowerCase().contains("cycle"));
    }

    @Test
    void dependencyEdit_isRejectedForUserWithoutScheduleEditPermission() {
        String pmToken = loginAndGetToken(PM_USER, PM_PASSWORD);
        Long projectId = createProject(pmToken, "CPM-RBAC");
        Long a = createTask(pmToken, projectId, "A", "2026-01-01", "2026-01-02");
        Long b = createTask(pmToken, projectId, "B", "2026-01-01", "2026-01-02");

        String memberToken = loginAndGetToken(MEMBER_USER, MEMBER_PASSWORD);
        ResponseEntity<Map> response = postAs(memberToken, "/api/task-dependencies",
                dependencyBody(a, b, "FS", 0), Map.class);

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode(),
                "TEAM_MEMBER lacks SCHEDULE_EDIT and must not be able to modify the dependency graph");
    }

    @Test
    void durationChangeOnCriticalTask_shiftsFloatProjectWide() {
        String pmToken = loginAndGetToken(PM_USER, PM_PASSWORD);
        Long projectId = createProject(pmToken, "CPM-SHIFT");
        Long a = createTask(pmToken, projectId, "A", "2026-01-01", "2026-01-02"); // duration 2
        Long b = createTask(pmToken, projectId, "B", "2026-01-01", "2026-01-05"); // duration 5 (critical)
        Long c = createTask(pmToken, projectId, "C", "2026-01-01", "2026-01-02"); // duration 2 (float 3)
        Long d = createTask(pmToken, projectId, "D", "2026-01-01", "2026-01-03"); // duration 3

        createDependency(pmToken, a, b, "FS", 0);
        createDependency(pmToken, a, c, "FS", 0);
        createDependency(pmToken, b, d, "FS", 0);
        createDependency(pmToken, c, d, "FS", 0);

        Map<String, Object> before = getAs(pmToken, "/api/projects/" + projectId + "/critical-path", Map.class).getBody();
        assertEquals(10, ((Number) before.get("projectDurationDays")).intValue());
        assertEquals(0, floatOf(before, b));
        assertEquals(3, floatOf(before, c));

        // Stretch C from 2 days to 8 days -> C becomes the longer branch and takes over the
        // critical path; B (previously critical) should now show positive float, and the
        // project should get longer.
        Map<String, String> scheduleBody = Map.of("startDate", "2026-01-01", "endDate", "2026-01-08");
        ResponseEntity<Map> patchResponse = patchAs(pmToken, "/api/tasks/" + c + "/schedule", scheduleBody, Map.class);
        assertEquals(HttpStatus.OK, patchResponse.getStatusCode());

        Map<String, Object> after = getAs(pmToken, "/api/projects/" + projectId + "/critical-path", Map.class).getBody();
        assertEquals(13, ((Number) after.get("projectDurationDays")).intValue(), "project should now take longer");
        assertEquals(0, floatOf(after, c), "C should now be on the critical path");
        assertEquals(3, floatOf(after, b), "B should now have positive float, having lost the critical path to C");
    }

    // ---- helpers ----

    private int floatOf(Map<String, Object> criticalPathResponse, Long taskId) {
        List<Map<String, Object>> tasks = (List<Map<String, Object>>) criticalPathResponse.get("tasks");
        for (Map<String, Object> t : tasks) {
            if (((Number) t.get("taskId")).longValue() == taskId) {
                return ((Number) t.get("totalFloat")).intValue();
            }
        }
        throw new IllegalStateException("task " + taskId + " not found in response");
    }

    private Long createProject(String token, String codePrefix) {
        Map<String, Object> req = new LinkedHashMap<>();
        req.put("code", codePrefix + "-" + System.nanoTime());
        req.put("name", codePrefix + " Test Project");
        req.put("startDate", LocalDate.of(2026, 1, 1).toString());
        ResponseEntity<Map> response = postAs(token, "/api/projects", req, Map.class);
        assertEquals(HttpStatus.CREATED, response.getStatusCode(), "project creation failed: " + response.getBody());
        return ((Number) response.getBody().get("id")).longValue();
    }

    private Long createTask(String token, Long projectId, String name, String startDate, String endDate) {
        Map<String, Object> req = new LinkedHashMap<>();
        req.put("projectId", projectId);
        req.put("taskName", name);
        req.put("startDate", startDate);
        req.put("endDate", endDate);
        req.put("plannedHours", 8);
        ResponseEntity<Map> response = postAs(token, "/api/tasks", req, Map.class);
        assertEquals(HttpStatus.CREATED, response.getStatusCode(), "task creation failed: " + response.getBody());
        return ((Number) response.getBody().get("taskId")).longValue();
    }

    private void createDependency(String token, Long predecessorId, Long successorId, String type, int lagDays) {
        ResponseEntity<Map> response = postAs(token, "/api/task-dependencies",
                dependencyBody(predecessorId, successorId, type, lagDays), Map.class);
        assertEquals(HttpStatus.CREATED, response.getStatusCode(), "dependency creation failed: " + response.getBody());
    }

    private Map<String, Object> dependencyBody(Long predecessorId, Long successorId, String type, int lagDays) {
        Map<String, Object> req = new LinkedHashMap<>();
        req.put("predecessorTaskId", predecessorId);
        req.put("successorTaskId", successorId);
        req.put("dependencyType", type);
        req.put("lagDays", lagDays);
        return req;
    }
}
