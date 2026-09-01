package com.projectflow.cpm;

import com.projectflow.service.cpm.CpmResult;
import com.projectflow.service.cpm.CriticalPathAlgorithm;
import com.projectflow.service.cpm.CyclicDependencyException;
import com.projectflow.service.cpm.DependencyEdge;
import com.projectflow.service.cpm.DependencyType;
import com.projectflow.service.cpm.TaskNode;
import com.projectflow.service.cpm.TaskSchedule;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pure-logic tests for {@link CriticalPathAlgorithm} — no Spring context, no database.
 * Fast and fully deterministic. Every non-trivial case is hand-computed in the comments
 * so the expected numbers can be independently checked against the assertions.
 */
class CriticalPathAlgorithmTest {

    private final CriticalPathAlgorithm algorithm = new CriticalPathAlgorithm();

    @Test
    @DisplayName("Linear chain A->B->C (all FS): whole chain is critical, all floats zero")
    void linearChainAllCriticalZeroFloat() {
        List<TaskNode> tasks = List.of(
                new TaskNode(1L, "A", 3),
                new TaskNode(2L, "B", 2),
                new TaskNode(3L, "C", 4)
        );
        List<DependencyEdge> edges = List.of(
                new DependencyEdge(1L, 2L, DependencyType.FS, 0),
                new DependencyEdge(2L, 3L, DependencyType.FS, 0)
        );

        CpmResult result = algorithm.calculate(tasks, edges, null);

        // A: ES=0 EF=3, B: ES=3 EF=5, C: ES=5 EF=9 -> project duration 9
        assertEquals(9, result.getProjectDurationDays());
        assertEquals(0, result.get(1L).getEarlyStart());
        assertEquals(3, result.get(1L).getEarlyFinish());
        assertEquals(3, result.get(2L).getEarlyStart());
        assertEquals(5, result.get(2L).getEarlyFinish());
        assertEquals(5, result.get(3L).getEarlyStart());
        assertEquals(9, result.get(3L).getEarlyFinish());

        for (Long id : List.of(1L, 2L, 3L)) {
            assertEquals(0, result.get(id).getTotalFloat(), "task " + id + " should have zero float");
            assertTrue(result.get(id).isCritical(), "task " + id + " should be on the critical path");
        }
        assertEquals(List.of(1L, 2L, 3L), result.getCriticalPath());
    }

    @Test
    @DisplayName("Diamond A->B, A->C, B->D, C->D: critical path runs through the longer branch")
    void diamondNetworkPicksLongerBranch() {
        // A(2) -> B(5) -> D(3)
        //      -> C(2) -> D
        // B is 3 days longer than C, so B is on the critical path and C has float = 3.
        List<TaskNode> tasks = List.of(
                new TaskNode(1L, "A", 2),
                new TaskNode(2L, "B", 5),
                new TaskNode(3L, "C", 2),
                new TaskNode(4L, "D", 3)
        );
        List<DependencyEdge> edges = List.of(
                new DependencyEdge(1L, 2L, DependencyType.FS, 0),
                new DependencyEdge(1L, 3L, DependencyType.FS, 0),
                new DependencyEdge(2L, 4L, DependencyType.FS, 0),
                new DependencyEdge(3L, 4L, DependencyType.FS, 0)
        );

        CpmResult result = algorithm.calculate(tasks, edges, null);

        // Hand check: ES_A=0 EF_A=2; ES_B=2 EF_B=7; ES_C=2 EF_C=4; ES_D=max(7,4)=7 EF_D=10
        assertEquals(10, result.getProjectDurationDays());
        assertEquals(7, result.get(2L).getEarlyFinish());
        assertEquals(4, result.get(3L).getEarlyFinish());
        assertEquals(7, result.get(4L).getEarlyStart());

        assertTrue(result.get(1L).isCritical());
        assertTrue(result.get(2L).isCritical(), "B (longer branch) must be critical");
        assertTrue(result.get(4L).isCritical());
        assertFalse(result.get(3L).isCritical(), "C (shorter branch) must NOT be critical");

        // durationDiff(B,C) = 5 - 2 = 3 -> C's float must be exactly 3
        assertEquals(3, result.get(3L).getTotalFloat());
        assertEquals(0, result.get(2L).getTotalFloat());

        assertEquals(List.of(1L, 2L, 4L), result.getCriticalPath());
    }

    @Test
    @DisplayName("All four dependency types (FS/SS/FF/SF) with lag days compute correct ES/EF/LS/LF")
    void allFourDependencyTypesWithLag() {
        // A(4) -FS lag1-> B(3)
        // A(4) -SS lag2-> C(2)
        // B(3) -FF lag0-> E(5)
        // C(2) -SF lag3-> E(5)
        List<TaskNode> tasks = List.of(
                new TaskNode(1L, "A", 4),
                new TaskNode(2L, "B", 3),
                new TaskNode(3L, "C", 2),
                new TaskNode(4L, "E", 5)
        );
        List<DependencyEdge> edges = List.of(
                new DependencyEdge(1L, 2L, DependencyType.FS, 1),
                new DependencyEdge(1L, 3L, DependencyType.SS, 2),
                new DependencyEdge(2L, 4L, DependencyType.FF, 0),
                new DependencyEdge(3L, 4L, DependencyType.SF, 3)
        );

        CpmResult result = algorithm.calculate(tasks, edges, null);

        // ---- Forward pass, hand-computed ----
        // ES_A=0, EF_A=4
        // ES_B = EF_A + lag(FS,1) = 4+1 = 5; EF_B = 5+3 = 8
        // ES_C = ES_A + lag(SS,2) = 0+2 = 2; EF_C = 2+2 = 4
        // ES_E: from B (FF,lag0): EF_B+0-dur_E = 8+0-5 = 3
        //       from C (SF,lag3): ES_C+3-dur_E = 2+3-5 = 0
        //       ES_E = max(3,0) = 3; EF_E = 3+5 = 8
        TaskSchedule a = result.get(1L);
        TaskSchedule b = result.get(2L);
        TaskSchedule c = result.get(3L);
        TaskSchedule e = result.get(4L);

        assertEquals(0, a.getEarlyStart());
        assertEquals(4, a.getEarlyFinish());
        assertEquals(5, b.getEarlyStart());
        assertEquals(8, b.getEarlyFinish());
        assertEquals(2, c.getEarlyStart());
        assertEquals(4, c.getEarlyFinish());
        assertEquals(3, e.getEarlyStart());
        assertEquals(8, e.getEarlyFinish());
        assertEquals(8, result.getProjectDurationDays());

        // ---- Backward pass, hand-computed ----
        // LF_E = 8 (sink), LS_E = 3
        // LF_B: succ E via FF lag0 -> LF_E - 0 = 8; LS_B = 8-3 = 5
        // LF_C: succ E via SF lag3 -> LF_E - 3 + dur_C(2) = 8-3+2 = 7; LS_C = 7-2 = 5
        // LF_A: succ B via FS lag1 -> LS_B - 1 = 4
        //       succ C via SS lag2 -> LS_C - 2 + dur_A(4) = 5-2+4 = 7
        //       LF_A = min(4,7) = 4; LS_A = 4-4 = 0
        assertEquals(3, e.getLateStart());
        assertEquals(8, e.getLateFinish());
        assertEquals(5, b.getLateStart());
        assertEquals(8, b.getLateFinish());
        assertEquals(5, c.getLateStart());
        assertEquals(7, c.getLateFinish());
        assertEquals(0, a.getLateStart());
        assertEquals(4, a.getLateFinish());

        // Floats: A=0, B=0, C=3 (not critical), E=0 -> critical path A -> B -> E
        assertEquals(0, a.getTotalFloat());
        assertEquals(0, b.getTotalFloat());
        assertEquals(3, c.getTotalFloat());
        assertEquals(0, e.getTotalFloat());
        assertFalse(c.isCritical());
        assertEquals(List.of(1L, 2L, 4L), result.getCriticalPath());
    }

    @Test
    @DisplayName("A cyclic dependency graph is rejected with a clear error, not an infinite loop")
    void cyclicGraphIsRejectedNotLooped() {
        List<TaskNode> tasks = List.of(
                new TaskNode(1L, "A", 2),
                new TaskNode(2L, "B", 2),
                new TaskNode(3L, "C", 2)
        );
        // A -> B -> C -> A : a cycle
        List<DependencyEdge> edges = List.of(
                new DependencyEdge(1L, 2L, DependencyType.FS, 0),
                new DependencyEdge(2L, 3L, DependencyType.FS, 0),
                new DependencyEdge(3L, 1L, DependencyType.FS, 0)
        );

        // Guard the test itself with a hard timeout: if the algorithm ever regressed into
        // an infinite loop instead of detecting the cycle, this test fails fast instead of
        // hanging the build forever.
        assertTimeoutPreemptively(Duration.ofSeconds(2), () -> {
            CyclicDependencyException ex = assertThrows(CyclicDependencyException.class,
                    () -> algorithm.calculate(tasks, edges, null));
            assertTrue(ex.getMessage().toLowerCase().contains("cycle"));
            assertFalse(ex.getInvolvedTaskIds().isEmpty());
        });
    }

    @Test
    @DisplayName("wouldCreateCycle rejects an edge that closes a loop, at write-time, before persisting")
    void wouldCreateCycleDetectsWriteTimeCycle() {
        // Existing: A -> B -> C
        List<DependencyEdge> existing = List.of(
                new DependencyEdge(1L, 2L, DependencyType.FS, 0),
                new DependencyEdge(2L, 3L, DependencyType.FS, 0)
        );
        Set<Long> allIds = Set.of(1L, 2L, 3L);

        // Adding C -> A would close the loop.
        DependencyEdge cyclic = new DependencyEdge(3L, 1L, DependencyType.FS, 0);
        assertTrue(algorithm.wouldCreateCycle(existing, cyclic, allIds));

        // Adding an unrelated, non-cyclic edge A -> C (a shortcut) must NOT be rejected.
        DependencyEdge shortcut = new DependencyEdge(1L, 3L, DependencyType.FS, 0);
        assertFalse(algorithm.wouldCreateCycle(existing, shortcut, allIds));
    }

    @Test
    @DisplayName("Larger 11-task mixed-dependency project: duration matches critical path, non-critical tasks have correct positive float")
    void largerRealisticProjectMixedDependencies() {
        // A small software-delivery network: Requirements -> Design/Architecture (parallel)
        // -> Backend/Frontend/DB (parallel) -> Integration -> Testing -> Deployment -> Training,
        // plus a Documentation task running alongside Backend Dev (SS with lag).
        List<TaskNode> tasks = List.of(
                new TaskNode(1L, "Requirements", 3),
                new TaskNode(2L, "Design", 4),
                new TaskNode(3L, "Architecture", 3),
                new TaskNode(4L, "Backend Dev", 6),
                new TaskNode(5L, "Frontend Dev", 5),
                new TaskNode(6L, "DB Setup", 2),
                new TaskNode(7L, "Integration", 4),
                new TaskNode(8L, "Testing", 5),
                new TaskNode(9L, "Documentation", 3),
                new TaskNode(10L, "Deployment", 2),
                new TaskNode(11L, "Training", 3)
        );
        List<DependencyEdge> edges = List.of(
                new DependencyEdge(1L, 2L, DependencyType.FS, 0),
                new DependencyEdge(1L, 3L, DependencyType.FS, 0),
                new DependencyEdge(2L, 4L, DependencyType.FS, 0),
                new DependencyEdge(2L, 5L, DependencyType.FS, 0),
                new DependencyEdge(3L, 6L, DependencyType.FS, 0),
                new DependencyEdge(4L, 7L, DependencyType.FS, 0),
                new DependencyEdge(5L, 7L, DependencyType.FS, 0),
                new DependencyEdge(6L, 7L, DependencyType.FS, 0),
                new DependencyEdge(7L, 8L, DependencyType.FS, 1),
                new DependencyEdge(4L, 9L, DependencyType.SS, 2),
                new DependencyEdge(8L, 10L, DependencyType.FS, 0),
                new DependencyEdge(10L, 11L, DependencyType.FF, 0)
        );

        CpmResult result = algorithm.calculate(tasks, edges, null);

        // Hand-computed critical chain: Requirements -> Design -> Backend Dev -> Integration
        // -> Testing -> Deployment -> Training, total duration 25 days.
        assertEquals(25, result.getProjectDurationDays());
        assertEquals(List.of(1L, 2L, 4L, 7L, 8L, 10L, 11L), result.getCriticalPath());

        for (Long id : List.of(1L, 2L, 4L, 7L, 8L, 10L, 11L)) {
            assertEquals(0, result.get(id).getTotalFloat(), "task " + id + " expected on critical path");
        }

        // Non-critical tasks with correct positive float (hand-computed):
        assertEquals(1, result.get(5L).getTotalFloat(), "Frontend Dev should have 1 day of float");
        assertEquals(5, result.get(3L).getTotalFloat(), "Architecture should have 5 days of float");
        assertEquals(5, result.get(6L).getTotalFloat(), "DB Setup should have 5 days of float");
        assertEquals(13, result.get(9L).getTotalFloat(), "Documentation should have 13 days of float");

        assertFalse(result.get(5L).isCritical());
        assertFalse(result.get(3L).isCritical());
        assertFalse(result.get(6L).isCritical());
        assertFalse(result.get(9L).isCritical());
    }
}
