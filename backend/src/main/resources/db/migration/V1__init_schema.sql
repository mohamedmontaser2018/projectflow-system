-- ProjectFlow initial schema
-- Conventions: every business table carries id, created_at, created_by, updated_at,
-- updated_by, status, version (optimistic locking). audit_logs is the one exception
-- called out explicitly in the spec (no status/version/updated columns of its own).

-- ===================== RBAC =====================

CREATE TABLE users (
    id              BIGSERIAL PRIMARY KEY,
    username        VARCHAR(100) NOT NULL UNIQUE,
    email           VARCHAR(255) NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL,
    full_name       VARCHAR(255) NOT NULL,
    active          BOOLEAN NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      BIGINT,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      BIGINT,
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE roles (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(100) NOT NULL UNIQUE,
    description     VARCHAR(500),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      BIGINT,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      BIGINT,
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE permissions (
    id              BIGSERIAL PRIMARY KEY,
    code            VARCHAR(100) NOT NULL UNIQUE,
    description     VARCHAR(500),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      BIGINT,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      BIGINT,
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE user_roles (
    user_id     BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id     BIGINT NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    assigned_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, role_id)
);

CREATE TABLE role_permissions (
    role_id       BIGINT NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    permission_id BIGINT NOT NULL REFERENCES permissions(id) ON DELETE CASCADE,
    PRIMARY KEY (role_id, permission_id)
);

CREATE TABLE refresh_tokens (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token       VARCHAR(500) NOT NULL UNIQUE,
    expires_at  TIMESTAMPTZ NOT NULL,
    revoked     BOOLEAN NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- ===================== Core project structure =====================

CREATE TABLE projects (
    id              BIGSERIAL PRIMARY KEY,
    code            VARCHAR(50) NOT NULL UNIQUE,
    name            VARCHAR(255) NOT NULL,
    description     TEXT,
    start_date      DATE NOT NULL,
    end_date        DATE,
    manager_id      BIGINT REFERENCES users(id),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      BIGINT,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      BIGINT,
    status          VARCHAR(30) NOT NULL DEFAULT 'PLANNING',
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE project_members (
    id              BIGSERIAL PRIMARY KEY,
    project_id      BIGINT NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    user_id         BIGINT NOT NULL REFERENCES users(id),
    project_role    VARCHAR(50) NOT NULL DEFAULT 'MEMBER',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      BIGINT,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      BIGINT,
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    version         BIGINT NOT NULL DEFAULT 0,
    UNIQUE (project_id, user_id)
);

CREATE TABLE project_phases (
    id              BIGSERIAL PRIMARY KEY,
    project_id      BIGINT NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    name            VARCHAR(255) NOT NULL,
    sequence_no     INT NOT NULL DEFAULT 0,
    start_date      DATE,
    end_date        DATE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      BIGINT,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      BIGINT,
    status          VARCHAR(30) NOT NULL DEFAULT 'PLANNING',
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE wbs_nodes (
    id              BIGSERIAL PRIMARY KEY,
    project_id      BIGINT NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    phase_id        BIGINT REFERENCES project_phases(id) ON DELETE CASCADE,
    parent_wbs_id   BIGINT REFERENCES wbs_nodes(id),
    code            VARCHAR(50) NOT NULL,
    name            VARCHAR(255) NOT NULL,
    sequence_no     INT NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      BIGINT,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      BIGINT,
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    version         BIGINT NOT NULL DEFAULT 0,
    UNIQUE (project_id, code)
);

CREATE TABLE tasks (
    task_id             BIGSERIAL PRIMARY KEY,
    project_id          BIGINT NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    wbs_id              BIGINT REFERENCES wbs_nodes(id),
    task_name           VARCHAR(255) NOT NULL,
    description          TEXT,
    assigned_to         BIGINT REFERENCES users(id),
    start_date          DATE NOT NULL,
    end_date            DATE NOT NULL,
    planned_hours       NUMERIC(9,2) NOT NULL DEFAULT 0,
    actual_hours        NUMERIC(9,2) NOT NULL DEFAULT 0,
    percentage_complete INT NOT NULL DEFAULT 0 CHECK (percentage_complete BETWEEN 0 AND 100),
    priority            VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    -- CPM-computed fields, refreshed each time the critical path is recalculated
    early_start         INT,
    early_finish        INT,
    late_start          INT,
    late_finish         INT,
    total_float         INT,
    is_critical         BOOLEAN NOT NULL DEFAULT FALSE,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by          BIGINT,
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by          BIGINT,
    status              VARCHAR(30) NOT NULL DEFAULT 'NOT_STARTED',
    version              BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_tasks_project ON tasks(project_id);
CREATE INDEX idx_tasks_assigned_to ON tasks(assigned_to);

CREATE TABLE task_dependencies (
    id                    BIGSERIAL PRIMARY KEY,
    predecessor_task_id   BIGINT NOT NULL REFERENCES tasks(task_id) ON DELETE CASCADE,
    successor_task_id     BIGINT NOT NULL REFERENCES tasks(task_id) ON DELETE CASCADE,
    dependency_type       VARCHAR(2) NOT NULL CHECK (dependency_type IN ('FS','SS','FF','SF')),
    lag_days              INT NOT NULL DEFAULT 0,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by            BIGINT,
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by            BIGINT,
    status                VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    version               BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_no_self_dependency CHECK (predecessor_task_id <> successor_task_id),
    UNIQUE (predecessor_task_id, successor_task_id)
);

CREATE INDEX idx_taskdep_pred ON task_dependencies(predecessor_task_id);
CREATE INDEX idx_taskdep_succ ON task_dependencies(successor_task_id);

CREATE TABLE milestones (
    id              BIGSERIAL PRIMARY KEY,
    project_id      BIGINT NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    name            VARCHAR(255) NOT NULL,
    target_date     DATE NOT NULL,
    achieved_date   DATE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      BIGINT,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      BIGINT,
    status          VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    version         BIGINT NOT NULL DEFAULT 0
);

-- ===================== Timesheets =====================

CREATE TABLE timesheets (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT NOT NULL REFERENCES users(id),
    work_date       DATE NOT NULL,
    total_hours     NUMERIC(5,2) NOT NULL DEFAULT 0,
    submitted       BOOLEAN NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      BIGINT,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      BIGINT,
    status          VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    version         BIGINT NOT NULL DEFAULT 0,
    UNIQUE (user_id, work_date)
);

CREATE TABLE timesheet_lines (
    id              BIGSERIAL PRIMARY KEY,
    timesheet_id    BIGINT NOT NULL REFERENCES timesheets(id) ON DELETE CASCADE,
    task_id         BIGINT NOT NULL REFERENCES tasks(task_id),
    hours           NUMERIC(5,2) NOT NULL CHECK (hours > 0),
    notes           VARCHAR(1000),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      BIGINT,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      BIGINT,
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_timesheet_lines_timesheet ON timesheet_lines(timesheet_id);

-- ===================== Budget / cost =====================

CREATE TABLE budgets (
    id              BIGSERIAL PRIMARY KEY,
    project_id      BIGINT NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    total_budget    NUMERIC(14,2) NOT NULL DEFAULT 0,
    currency        VARCHAR(10) NOT NULL DEFAULT 'USD',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      BIGINT,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      BIGINT,
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE budget_lines (
    id              BIGSERIAL PRIMARY KEY,
    budget_id       BIGINT NOT NULL REFERENCES budgets(id) ON DELETE CASCADE,
    category        VARCHAR(100) NOT NULL,
    planned_amount  NUMERIC(14,2) NOT NULL DEFAULT 0,
    actual_amount   NUMERIC(14,2) NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      BIGINT,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      BIGINT,
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE project_costs (
    id              BIGSERIAL PRIMARY KEY,
    project_id      BIGINT NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    cost_date       DATE NOT NULL,
    amount          NUMERIC(14,2) NOT NULL,
    category        VARCHAR(100),
    description     VARCHAR(500),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      BIGINT,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      BIGINT,
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    version         BIGINT NOT NULL DEFAULT 0
);

-- ===================== Risk / issue / change =====================

CREATE TABLE risks (
    id              BIGSERIAL PRIMARY KEY,
    project_id      BIGINT NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    title           VARCHAR(255) NOT NULL,
    description     TEXT,
    probability     VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    impact          VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    owner_id        BIGINT REFERENCES users(id),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      BIGINT,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      BIGINT,
    status          VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE issues (
    id              BIGSERIAL PRIMARY KEY,
    project_id      BIGINT NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    title           VARCHAR(255) NOT NULL,
    description     TEXT,
    priority        VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    reported_by     BIGINT REFERENCES users(id),
    assigned_to     BIGINT REFERENCES users(id),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      BIGINT,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      BIGINT,
    status          VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE change_requests (
    id              BIGSERIAL PRIMARY KEY,
    project_id      BIGINT NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    title           VARCHAR(255) NOT NULL,
    description     TEXT,
    requested_by    BIGINT REFERENCES users(id),
    approved_by     BIGINT REFERENCES users(id),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      BIGINT,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      BIGINT,
    status          VARCHAR(30) NOT NULL DEFAULT 'SUBMITTED',
    version         BIGINT NOT NULL DEFAULT 0
);

-- ===================== Documents / comments / notifications / approvals =====================

CREATE TABLE documents (
    id              BIGSERIAL PRIMARY KEY,
    project_id      BIGINT NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    name            VARCHAR(255) NOT NULL,
    file_url        VARCHAR(1000) NOT NULL,
    uploaded_by     BIGINT REFERENCES users(id),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      BIGINT,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      BIGINT,
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE comments (
    id              BIGSERIAL PRIMARY KEY,
    entity_type     VARCHAR(50) NOT NULL,
    entity_id       BIGINT NOT NULL,
    user_id         BIGINT NOT NULL REFERENCES users(id),
    body            TEXT NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      BIGINT,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      BIGINT,
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_comments_entity ON comments(entity_type, entity_id);

CREATE TABLE notifications (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT NOT NULL REFERENCES users(id),
    message         VARCHAR(1000) NOT NULL,
    link            VARCHAR(500),
    is_read         BOOLEAN NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      BIGINT,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      BIGINT,
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_notifications_user ON notifications(user_id);

CREATE TABLE approvals (
    id              BIGSERIAL PRIMARY KEY,
    entity_type     VARCHAR(50) NOT NULL,
    entity_id       BIGINT NOT NULL,
    approver_id     BIGINT NOT NULL REFERENCES users(id),
    decided_at      TIMESTAMPTZ,
    comments        VARCHAR(1000),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      BIGINT,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      BIGINT,
    status          VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_approvals_entity ON approvals(entity_type, entity_id);

-- ===================== Audit =====================

CREATE TABLE audit_logs (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT REFERENCES users(id),
    entity          VARCHAR(100) NOT NULL,
    entity_id       BIGINT,
    action          VARCHAR(50) NOT NULL,
    old_value       TEXT,
    new_value       TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_audit_logs_entity ON audit_logs(entity, entity_id);
