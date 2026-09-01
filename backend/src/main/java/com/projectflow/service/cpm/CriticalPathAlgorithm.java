package com.projectflow.service.cpm;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Pure, dependency-free implementation of the Critical Path Method (CPM).
 *
 * <p>Given a set of tasks and typed, lagged dependencies between them, this class runs:</p>
 * <ol>
 *   <li><b>Topological sort</b> (Kahn's algorithm) over the dependency DAG. If the graph
 *       contains a cycle, not every node can be ordered and a {@link CyclicDependencyException}
 *       is thrown instead of looping forever or producing a nonsensical schedule.</li>
 *   <li><b>Forward pass</b> in topological order: Early Start (ES) / Early Finish (EF) for
 *       every task, respecting the dependency type (FS/SS/FF/SF) and lag/lead days.</li>
 *   <li><b>Backward pass</b> in reverse topological order: Late Start (LS) / Late Finish (LF),
 *       working back from the project end (explicit, or the forward pass's computed finish).</li>
 *   <li><b>Total float</b> = LS - ES (equivalently LF - EF). Zero-float tasks are critical;
 *       the longest chain of them from a source to a sink is the critical path.</li>
 * </ol>
 *
 * <p>All times are whole-day offsets from a project "day zero" (typically the project or
 * phase start date) rather than {@code LocalDate}s, so the core algorithm has no calendar
 * concerns (weekends/holidays are a scheduling-calendar feature that can be layered on top
 * by whoever converts offsets to real dates).</p>
 */
public final class CriticalPathAlgorithm {

    /**
     * Runs the full CPM forward + backward pass.
     *
     * @param tasks               every task in the network (must include both ends of every edge)
     * @param edges               the dependency edges between those tasks
     * @param explicitProjectEnd  optional day-offset for a mandated project end; if null, the
     *                            project end is the forward pass's own computed finish (the max EF)
     * @return the computed schedule for every task, plus the ordered critical path
     * @throws CyclicDependencyException if the dependency graph contains a cycle
     */
    public CpmResult calculate(List<TaskNode> tasks, List<DependencyEdge> edges, Integer explicitProjectEnd) {
        if (tasks == null || tasks.isEmpty()) {
            return new CpmResult(Map.of(), List.of(), 0);
        }
        Map<Long, TaskNode> nodesById = new LinkedHashMap<>();
        for (TaskNode t : tasks) {
            if (nodesById.put(t.getId(), t) != null) {
                throw new IllegalArgumentException("Duplicate task id in network: " + t.getId());
            }
        }
        validateEdgesReferenceKnownTasks(edges, nodesById.keySet());

        Map<Long, List<DependencyEdge>> outgoing = groupBy(edges, DependencyEdge::getPredecessorId);
        Map<Long, List<DependencyEdge>> incoming = groupBy(edges, DependencyEdge::getSuccessorId);

        List<Long> topoOrder = topologicalSort(nodesById.keySet(), edges, outgoing);

        // ---- Forward pass: Early Start / Early Finish ----
        Map<Long, Integer> earlyStart = new HashMap<>();
        Map<Long, Integer> earlyFinish = new HashMap<>();
        for (Long taskId : topoOrder) {
            TaskNode node = nodesById.get(taskId);
            List<DependencyEdge> preds = incoming.getOrDefault(taskId, List.of());
            int es = 0;
            for (DependencyEdge e : preds) {
                int predEs = earlyStart.get(e.getPredecessorId());
                int predEf = earlyFinish.get(e.getPredecessorId());
                int candidate = switch (e.getType()) {
                    case FS -> predEf + e.getLagDays();
                    case SS -> predEs + e.getLagDays();
                    case FF -> predEf + e.getLagDays() - node.getDurationDays();
                    case SF -> predEs + e.getLagDays() - node.getDurationDays();
                };
                es = Math.max(es, candidate);
            }
            earlyStart.put(taskId, es);
            earlyFinish.put(taskId, es + node.getDurationDays());
        }

        int computedProjectEnd = earlyFinish.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        int projectEnd = explicitProjectEnd != null ? explicitProjectEnd : computedProjectEnd;

        // ---- Backward pass: Late Start / Late Finish ----
        Map<Long, Integer> lateStart = new HashMap<>();
        Map<Long, Integer> lateFinish = new HashMap<>();
        List<Long> reverseTopoOrder = new ArrayList<>(topoOrder);
        java.util.Collections.reverse(reverseTopoOrder);
        for (Long taskId : reverseTopoOrder) {
            TaskNode node = nodesById.get(taskId);
            List<DependencyEdge> succs = outgoing.getOrDefault(taskId, List.of());
            int lf;
            if (succs.isEmpty()) {
                lf = projectEnd;
            } else {
                lf = Integer.MAX_VALUE;
                for (DependencyEdge e : succs) {
                    int succLs = lateStart.get(e.getSuccessorId());
                    int succLf = lateFinish.get(e.getSuccessorId());
                    int candidate = switch (e.getType()) {
                        case FS -> succLs - e.getLagDays();
                        case SS -> succLs - e.getLagDays() + node.getDurationDays();
                        case FF -> succLf - e.getLagDays();
                        case SF -> succLf - e.getLagDays() + node.getDurationDays();
                    };
                    lf = Math.min(lf, candidate);
                }
            }
            lateFinish.put(taskId, lf);
            lateStart.put(taskId, lf - node.getDurationDays());
        }

        Map<Long, TaskSchedule> schedules = new LinkedHashMap<>();
        for (Long taskId : topoOrder) {
            schedules.put(taskId, new TaskSchedule(
                    taskId,
                    earlyStart.get(taskId),
                    earlyFinish.get(taskId),
                    lateStart.get(taskId),
                    lateFinish.get(taskId)
            ));
        }

        List<Long> criticalPath = buildCriticalPath(topoOrder, schedules, outgoing);

        return new CpmResult(schedules, criticalPath, projectEnd);
    }

    /**
     * Checks whether adding {@code candidate} to the existing graph of {@code existingEdges}
     * (over {@code allTaskIds}) would introduce a cycle. Intended to be called at write-time
     * (before persisting a new dependency) so an invalid edge is rejected immediately rather
     * than silently corrupting the schedule.
     */
    public boolean wouldCreateCycle(List<DependencyEdge> existingEdges, DependencyEdge candidate, Set<Long> allTaskIds) {
        if (candidate.getPredecessorId().equals(candidate.getSuccessorId())) {
            return true;
        }
        Map<Long, List<Long>> adjacency = new HashMap<>();
        for (DependencyEdge e : existingEdges) {
            adjacency.computeIfAbsent(e.getPredecessorId(), k -> new ArrayList<>()).add(e.getSuccessorId());
        }
        // A new edge predecessor -> successor creates a cycle iff `successor` can already
        // reach `predecessor` via the existing graph (that path plus the new edge is a cycle).
        Long start = candidate.getSuccessorId();
        Long target = candidate.getPredecessorId();
        if (start.equals(target)) {
            return true;
        }
        Set<Long> visited = new HashSet<>();
        Deque<Long> stack = new ArrayDeque<>();
        stack.push(start);
        while (!stack.isEmpty()) {
            Long current = stack.pop();
            if (current.equals(target)) {
                return true;
            }
            if (!visited.add(current)) {
                continue;
            }
            for (Long next : adjacency.getOrDefault(current, List.of())) {
                if (!visited.contains(next)) {
                    stack.push(next);
                }
            }
        }
        return false;
    }

    private void validateEdgesReferenceKnownTasks(List<DependencyEdge> edges, Set<Long> knownIds) {
        for (DependencyEdge e : edges) {
            if (!knownIds.contains(e.getPredecessorId())) {
                throw new IllegalArgumentException("Dependency references unknown predecessor task " + e.getPredecessorId());
            }
            if (!knownIds.contains(e.getSuccessorId())) {
                throw new IllegalArgumentException("Dependency references unknown successor task " + e.getSuccessorId());
            }
        }
    }

    private Map<Long, List<DependencyEdge>> groupBy(List<DependencyEdge> edges, java.util.function.Function<DependencyEdge, Long> key) {
        Map<Long, List<DependencyEdge>> map = new HashMap<>();
        for (DependencyEdge e : edges) {
            map.computeIfAbsent(key.apply(e), k -> new ArrayList<>()).add(e);
        }
        return map;
    }

    /**
     * Kahn's algorithm. Returns a valid topological order of all node ids. Throws
     * {@link CyclicDependencyException} (naming the tasks still stuck with unresolved
     * in-edges) if the graph is cyclic — this is what guarantees the algorithm terminates
     * instead of looping forever on a cyclic input.
     */
    private List<Long> topologicalSort(Set<Long> allIds, List<DependencyEdge> edges, Map<Long, List<DependencyEdge>> outgoing) {
        Map<Long, Integer> inDegree = new HashMap<>();
        for (Long id : allIds) {
            inDegree.put(id, 0);
        }
        for (DependencyEdge e : edges) {
            inDegree.merge(e.getSuccessorId(), 1, Integer::sum);
        }

        Deque<Long> queue = new ArrayDeque<>();
        // Deterministic order: iterate allIds in insertion order for reproducible results.
        for (Long id : allIds) {
            if (inDegree.get(id) == 0) {
                queue.addLast(id);
            }
        }

        List<Long> order = new ArrayList<>();
        while (!queue.isEmpty()) {
            Long current = queue.pollFirst();
            order.add(current);
            for (DependencyEdge e : outgoing.getOrDefault(current, List.of())) {
                Long succ = e.getSuccessorId();
                int remaining = inDegree.merge(succ, -1, Integer::sum);
                if (remaining == 0) {
                    queue.addLast(succ);
                }
            }
        }

        if (order.size() != allIds.size()) {
            Set<Long> resolved = new HashSet<>(order);
            List<Long> stuck = new ArrayList<>();
            for (Long id : allIds) {
                if (!resolved.contains(id)) {
                    stuck.add(id);
                }
            }
            throw new CyclicDependencyException(
                    "Dependency graph contains a cycle involving task(s): " + stuck, stuck);
        }
        return order;
    }

    /**
     * Builds one longest chain of critical (zero-float) tasks from a source (no critical
     * predecessor) to a sink (no critical successor), for a human-readable "the critical
     * path is A -> B -> D" style result. All zero-float tasks (not just this chain) are
     * "on the critical path" in the CPM sense; callers that need the full set can filter
     * {@link CpmResult#getSchedules()} by {@link TaskSchedule#isCritical()}.
     */
    private List<Long> buildCriticalPath(List<Long> topoOrder, Map<Long, TaskSchedule> schedules, Map<Long, List<DependencyEdge>> outgoing) {
        Set<Long> critical = new HashSet<>();
        for (Map.Entry<Long, TaskSchedule> entry : schedules.entrySet()) {
            if (entry.getValue().isCritical()) {
                critical.add(entry.getKey());
            }
        }
        if (critical.isEmpty()) {
            return List.of();
        }

        // Longest-path-by-node-count DP over the critical subgraph, in topological order:
        // for each critical task, relax its critical successors' best chain length.
        Map<Long, Integer> chainLength = new HashMap<>();
        Map<Long, Long> chainPrev = new HashMap<>();
        Long best = null;
        for (Long id : topoOrder) {
            if (!critical.contains(id)) continue;
            chainLength.putIfAbsent(id, 1);
            for (DependencyEdge e : outgoing.getOrDefault(id, List.of())) {
                Long succ = e.getSuccessorId();
                if (!critical.contains(succ)) continue;
                int candidate = chainLength.get(id) + 1;
                if (candidate > chainLength.getOrDefault(succ, 1)) {
                    chainLength.put(succ, candidate);
                    chainPrev.put(succ, id);
                }
            }
            if (best == null || chainLength.get(id) > chainLength.get(best)) {
                best = id;
            }
        }

        List<Long> path = new ArrayList<>();
        Long cursor = best;
        while (cursor != null) {
            path.add(cursor);
            cursor = chainPrev.get(cursor);
        }
        java.util.Collections.reverse(path);
        return path;
    }
}
