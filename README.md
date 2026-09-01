# ProjectFlow

A Jira / MS-Project style Project Management System — Spring Boot + PostgreSQL backend,
Next.js web app, Flutter mobile app — built around a real, from-scratch implementation of
the **Critical Path Method (CPM)** for project scheduling.

## Why CPM is the heart of this project

Most "project management" portfolio pieces are CRUD screens over a `tasks` table. The
interesting computer-science problem in project scheduling is: **given a project's tasks
and their dependencies, what is the minimum possible project duration, which tasks
determine it, and how much slack does everything else have?** That's the Critical Path
Method, and it's a genuine graph algorithm, not a form.

`CriticalPathAlgorithm` (`backend/src/main/java/com/projectflow/service/cpm/`) is a pure,
framework-free Java class — no Spring, no JPA, no database — that:

1. **Topologically sorts** the task dependency graph (Kahn's algorithm). If the graph has
   a cycle, not every task can be ordered, and a `CyclicDependencyException` is thrown
   instead of looping forever or silently producing a nonsensical schedule.
2. **Forward pass**: computes Early Start (ES) and Early Finish (EF) for every task, in
   topological order, respecting each dependency's type and lag:
   - `FS` (Finish-to-Start): `succ.ES >= pred.EF + lag`
   - `SS` (Start-to-Start): `succ.ES >= pred.ES + lag`
   - `FF` (Finish-to-Finish): `succ.EF >= pred.EF + lag`
   - `SF` (Start-to-Finish): `succ.EF >= pred.ES + lag`
3. **Backward pass**: computes Late Start (LS) and Late Finish (LF) working backward from
   the project end (or the forward pass's own computed finish, if none is given), using the
   symmetric constraint for each dependency type.
4. **Total float** = `LS - ES` (equivalently `LF - EF`). Tasks with **zero float** are on
   the critical path — the longest path through the network, and the minimum possible
   project duration. Everything else has slack equal to its float.
5. **Write-time cycle rejection**: before a new dependency is persisted,
   `TaskDependencyService` runs a lightweight reachability check
   (`CriticalPathAlgorithm.wouldCreateCycle`) — if the successor can already reach the
   predecessor through existing dependencies, the new edge would close a loop and is
   rejected with `409 Conflict`, before anything hits the database.

`CriticalPathService` is the thin Spring-managed adapter: it loads a project's `Task` and
`TaskDependency` rows, converts them into the algorithm's plain `TaskNode`/`DependencyEdge`
inputs, runs the algorithm, and writes ES/EF/LS/LF/float/critical back onto each task row.
Every dependency create/delete and every task duration change triggers a full
recalculation, so float numbers are always current project-wide — not just for the two
tasks directly touched by an edit.

The algorithm is unit-tested with zero database dependency (`CriticalPathAlgorithmTest`,
`backend/src/test/java/com/projectflow/cpm/`) — a linear chain, a diamond network where the
longer branch wins the critical path, all four dependency types with lag days (hand-checked
in the test comments), cycle detection guarded by a hard timeout so a regression can't hang
the build, and an 11-task realistic network. Separately, `CriticalPathIntegrationTest`
proves the same behavior end-to-end through the real REST API against a real PostgreSQL
database: building a diamond network, reading back the computed critical path, rejecting a
cycle-forming edit, enforcing RBAC on schedule edits, and confirming a duration change on a
critical-path task shifts float project-wide.

## Secondary correctness story: concurrency-safe timesheet cap

A user's total logged hours for a single day, across every task, cannot exceed a
configurable daily cap (16h by default). This has to hold even when two timesheet-line
submissions for the same user/day land at (almost) exactly the same instant — each looking
valid in isolation (e.g. "0h logged so far, this brings me to 10h, fine") is not enough;
they have to be *jointly* valid.

Rather than a `SELECT ... FOR UPDATE` on the timesheet header row (which doesn't exist yet
for the very first submission of the day), `TimesheetService` takes a Postgres **transaction
advisory lock** keyed by `(userId, workDate)` at the top of the transaction
(`pg_advisory_xact_lock`, auto-released on commit/rollback). That serializes every
concurrent submission for the same user/day — including the find-or-create of the header
row — so the cap check and the insert happen atomically as a unit.

`TimesheetConcurrencyIntegrationTest` proves this with 10 threads each submitting 2h for the
same user/day (20h requested against a 16h cap) through the real HTTP API: exactly 8 commit,
2 are rejected with `409 Conflict`, and the accepted total never exceeds the cap.

## RBAC / audit scaffolding

`users, roles, permissions, user_roles, role_permissions` drive Spring Security method
authorization (`@PreAuthorize("hasAuthority('SCHEDULE_EDIT')")` etc.) via JWT access tokens
+ opaque, rotating refresh tokens. Every business table carries
`id, created_at, created_by, updated_at, updated_by, status, version` (populated
automatically by Spring Data JPA auditing off the authenticated principal); every schedule
mutation and every rejected write (cycle, cap) is recorded in the append-only `audit_logs`
table.

Seed roles: `ADMIN` (everything), `PROJECT_MANAGER` (everything but user management —
including `SCHEDULE_EDIT`), `TEAM_MEMBER` (`SCHEDULE_VIEW` + `TIMESHEET_SUBMIT` +
`DOCUMENT_MANAGE`, no schedule edit rights), `VIEWER` (read-only). Seed users:
`admin` / `Admin@123`, `pm1` / `Manager@123`, `member1` / `Member@123`.

## Project structure

```
Project
 +-- Phase
 |    +-- WBS
 |         +-- Task (many, with typed FS/SS/FF/SF dependencies + lag)
 +-- Milestones
 +-- Resources (project_members)
 +-- Budget (budgets, budget_lines, project_costs)
 +-- Risks / Issues / Change Requests
 +-- Documents / Comments / Notifications / Approvals
```

## What was deliberately scoped down, and why

This is one project in a larger portfolio; the brief itself says not to build every listed
module as full CRUD — that produces shallow, undertested sprawl. The full entity model
(24 business tables + RBAC) is implemented as real schema + JPA entities + repositories, and
every table is reachable through the API surface needed to exercise it, but only a few
flows got a full service/controller/UI build-out: **projects, tasks, dependencies + CPM
(the centerpiece), and timesheets (the concurrency story)**. Risks, issues, change
requests, budgets, documents, comments, notifications, and approvals have complete schema,
entities, and repositories, ready for a service/controller layer, but were not built out to
full CRUD + UI — that would have diluted engineering effort away from the two things this
project is actually trying to prove: a correct CPM implementation, and a correct
concurrency-safe business rule.

The web app is scoped to the flows that showcase the backend: login, a project dashboard, a
project detail view (phases/WBS/tasks/dependencies), a **critical path view** (the
centerpiece — ES/EF/LS/LF/float per task, the critical path highlighted, total project
duration), timesheets, and approvals. The mobile app is scoped to the product spec's own
stated mobile focus: authentication, my tasks (with update-progress), timesheets,
approvals, profile — not the full 8-capability list, which would again be shallow sprawl
across a second client.

## Stack

| Layer | Tech |
|---|---|
| Backend | Java 22, Spring Boot 4, Spring Security (JWT), Spring Data JPA, Flyway, PostgreSQL |
| Web | Next.js, TypeScript, Tailwind CSS |
| Mobile | Flutter, Dart, Riverpod, go_router |
| Infra | Docker / docker-compose, GitHub Actions CI (real Postgres service) |

## Running locally

```bash
docker compose up --build
# backend  -> http://localhost:8087  (Swagger UI at /swagger-ui.html)
# frontend -> http://localhost:3000
```

Or run each piece directly against a local Postgres:

```bash
# Backend (expects Postgres at localhost:5432, db "projectflow", user/pass "projectflow")
cd backend && ./gradlew bootRun

# Frontend
cd frontend && npm install && npm run dev

# Mobile
cd mobile && flutter pub get && flutter run
```

## Testing

```bash
# Backend: pure CPM algorithm tests + real-Postgres integration tests
cd backend && ./gradlew test

# Frontend
cd frontend && npm run build

# Mobile
cd mobile && flutter analyze && flutter test
```
