// Shared domain types for the ProjectFlow frontend.
// These mirror the (invented) shapes returned by the Spring Boot backend.
// Field names use camelCase to match typical Jackson JSON serialization
// of the backend's snake_case DB columns (task_name -> taskName, etc.).

export type ProjectStatus =
  | "PLANNED"
  | "IN_PROGRESS"
  | "ON_HOLD"
  | "COMPLETED"
  | "CANCELLED";

export interface Project {
  id: string;
  name: string;
  description?: string;
  status: ProjectStatus;
  progressPercentage?: number;
  startDate?: string;
  endDate?: string;
}

export interface Phase {
  id: string;
  projectId: string;
  name: string;
  sequence?: number;
  status?: string;
}

export interface WbsNode {
  id: string;
  projectId: string;
  code: string;
  name: string;
  parentId?: string | null;
}

export type TaskPriority = "LOW" | "MEDIUM" | "HIGH" | "CRITICAL";
export type TaskStatus =
  | "NOT_STARTED"
  | "IN_PROGRESS"
  | "BLOCKED"
  | "COMPLETED";

export interface Task {
  id: string;
  projectId: string;
  wbsNodeId?: string | null;
  phaseId?: string | null;
  taskName: string;
  assignedTo?: string;
  startDate?: string;
  endDate?: string;
  plannedHours?: number;
  percentageComplete?: number;
  priority?: TaskPriority;
  status?: TaskStatus;
}

export type DependencyType = "FS" | "SS" | "FF" | "SF";

export interface Dependency {
  id: string;
  predecessorTaskId: string;
  predecessorTaskName?: string;
  successorTaskId: string;
  successorTaskName?: string;
  type: DependencyType;
  lagDays: number;
}

// ---------------------------------------------------------------------------
// Critical Path Method (CPM) response shape.
//
// Invented contract for: GET /api/projects/{id}/critical-path
//
// {
//   "projectId": "uuid",
//   "projectDurationDays": 42,
//   "criticalPath": ["taskId1", "taskId3", "taskId7"],   // ordered chain
//   "tasks": [
//     {
//       "taskId": "uuid",
//       "taskName": "Design DB schema",
//       "earlyStart": 0,
//       "earlyFinish": 5,
//       "lateStart": 0,
//       "lateFinish": 5,
//       "totalFloat": 0,
//       "isCritical": true
//     },
//     ...
//   ]
// }
//
// ES/EF/LS/LF are expressed as integer day offsets from project start
// (day 0 = project start), which is a common, backend-friendly way to
// represent a forward/backward pass result without timezone concerns.
// ---------------------------------------------------------------------------

export interface CpmTaskResult {
  taskId: string;
  taskName: string;
  earlyStart: number;
  earlyFinish: number;
  lateStart: number;
  lateFinish: number;
  totalFloat: number;
  isCritical: boolean;
}

export interface CriticalPathResponse {
  projectId: string;
  projectDurationDays: number;
  criticalPath: string[];
  tasks: CpmTaskResult[];
}

export interface TimesheetEntry {
  id: string;
  taskId: string;
  taskName?: string;
  workDate: string; // YYYY-MM-DD
  hours: number;
  notes?: string;
}

export type ApprovalStatus = "PENDING" | "APPROVED" | "REJECTED";

export interface ApprovalItem {
  id: string;
  type: string;
  description: string;
  requestedBy?: string;
  requestedAt?: string;
  status: ApprovalStatus;
}
