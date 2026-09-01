-- Seed roles, permissions, role-permission mappings, and a starter user per role.
-- Passwords are BCrypt hashes (strength 10) of the plaintext noted in each comment;
-- these are seed/demo credentials only, not meant for production use.

INSERT INTO roles (name, description) VALUES
    ('ADMIN', 'Full system access, user and role management'),
    ('PROJECT_MANAGER', 'Manages projects, schedule, budget, and approvals'),
    ('TEAM_MEMBER', 'Works assigned tasks, logs time'),
    ('VIEWER', 'Read-only access');

INSERT INTO permissions (code, description) VALUES
    ('USER_MANAGE', 'Create/update/deactivate users and role assignments'),
    ('PROJECT_MANAGE', 'Create/update projects, phases, WBS, milestones'),
    ('SCHEDULE_EDIT', 'Create/update tasks and task dependencies (drives CPM recalculation)'),
    ('SCHEDULE_VIEW', 'View tasks, dependencies, and critical path results'),
    ('TIMESHEET_SUBMIT', 'Log and submit own timesheet hours'),
    ('TIMESHEET_APPROVE', 'Approve/reject submitted timesheets'),
    ('BUDGET_MANAGE', 'Create/update budgets and budget lines'),
    ('RISK_ISSUE_MANAGE', 'Create/update risks, issues, change requests'),
    ('APPROVAL_DECIDE', 'Approve or reject pending approval items'),
    ('DOCUMENT_MANAGE', 'Upload/manage project documents'),
    ('AUDIT_VIEW', 'View audit log history');

-- ADMIN: everything
INSERT INTO role_permissions (role_id, permission_id)
SELECT (SELECT id FROM roles WHERE name = 'ADMIN'), id FROM permissions;

-- PROJECT_MANAGER: everything except user management
INSERT INTO role_permissions (role_id, permission_id)
SELECT (SELECT id FROM roles WHERE name = 'PROJECT_MANAGER'), id
FROM permissions WHERE code <> 'USER_MANAGE';

-- TEAM_MEMBER: view schedule, submit own timesheets
INSERT INTO role_permissions (role_id, permission_id)
SELECT (SELECT id FROM roles WHERE name = 'TEAM_MEMBER'), id
FROM permissions WHERE code IN ('SCHEDULE_VIEW', 'TIMESHEET_SUBMIT', 'DOCUMENT_MANAGE');

-- VIEWER: read-only
INSERT INTO role_permissions (role_id, permission_id)
SELECT (SELECT id FROM roles WHERE name = 'VIEWER'), id
FROM permissions WHERE code IN ('SCHEDULE_VIEW', 'AUDIT_VIEW');

-- Seed users: admin / Admin@123, pm1 / Manager@123, member1 / Member@123
INSERT INTO users (username, email, password_hash, full_name, active) VALUES
    ('admin', 'admin@projectflow.local', '$2a$10$ByCLLzftTCOT6LGax1i8ve.VhJrXY.62kPWnNLkmEDTC/VmaQY4wi', 'System Administrator', TRUE),
    ('pm1', 'pm1@projectflow.local', '$2a$10$t7Nwb4MEHR9NwKrqlOOojeQe4zAcqGDnyuW5Mj6gIifrFu9EPMmNC', 'Priya Manager', TRUE),
    ('member1', 'member1@projectflow.local', '$2a$10$NxCpJu3arJnw5f666Xp.quKSngxLByJKaYHg/cemfKWzwCHW/NFvS', 'Sam Member', TRUE);

INSERT INTO user_roles (user_id, role_id)
SELECT (SELECT id FROM users WHERE username = 'admin'), (SELECT id FROM roles WHERE name = 'ADMIN');
INSERT INTO user_roles (user_id, role_id)
SELECT (SELECT id FROM users WHERE username = 'pm1'), (SELECT id FROM roles WHERE name = 'PROJECT_MANAGER');
INSERT INTO user_roles (user_id, role_id)
SELECT (SELECT id FROM users WHERE username = 'member1'), (SELECT id FROM roles WHERE name = 'TEAM_MEMBER');
