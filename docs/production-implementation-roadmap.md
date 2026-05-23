# Production Implementation Roadmap

## 1. Purpose

This roadmap defines the implementation order for evolving TaskGraph into a production-like task management system.

The goal is to avoid building features in a confusing order.

Recommended direction:

```txt
MySQL core first
Graph dependency analysis next
Auth later
Redis is included for auth/rate-limit temporary state
```

## 2. Guiding Principles

1. Keep each phase shippable.
2. Do not add authentication before project/task behavior is clear.
3. Keep task dependency traversal in Neo4j.
4. Keep auth, projects, tasks, members, comments, and audit logs in MySQL.
5. Use Redis for temporary state only.
6. Add tests at the same time as each feature.

## 3. Phase Overview

| Phase | Goal | Main DB | Output |
| --- | --- | --- | --- |
| 1 | MySQL project + task core | MySQL | Projects, tasks, project members |
| 2 | Task dependency graph | Neo4j | `TaskRef -[:DEPENDS_ON]-> TaskRef` |
| 3 | Graph importance | Neo4j | Impact count and ranking |
| 4 | Authorization rules | MySQL + Service | Role-based permission checks |
| 5 | MySQL users | MySQL | Durable user accounts |
| 6 | Authentication | MySQL + Redis | Login, tokens, sessions |
| 7 | Comments | MySQL | Task comments |
| 8 | Audit logs | MySQL | Important action history |
| 9 | Redis production features | Redis | Rate limits, counters, session TTL |

## 4. Phase 1: Project + Project-Scoped Tasks

Goal:

```txt
Add Project as the parent of Task.
```

MySQL tables:

```txt
projects
project_members
tasks
```

APIs:

```txt
POST /api/projects
GET  /api/projects
GET  /api/projects/{projectId}
PATCH /api/projects/{projectId}
DELETE /api/projects/{projectId}

POST /api/projects/{projectId}/tasks
GET  /api/projects/{projectId}/tasks
GET  /api/projects/{projectId}/tasks/available
```

Completion criteria:

1. A project can be created.
2. Tasks can be created under a project.
3. Tasks can be listed by project.
4. Available tasks can be calculated by project.

## 5. Phase 2: Project Task Dependency Rules

Goal:

```txt
Make dependency rules project-aware.
```

Rules:

1. A task can depend only on a task in the same project.
2. Self-dependency is rejected.
3. Cyclic dependency is rejected.
4. Duplicate dependency is idempotent.

APIs:

```txt
POST   /api/tasks/{taskId}/dependencies/{dependencyId}
DELETE /api/tasks/{taskId}/dependencies/{dependencyId}
GET    /api/tasks/{taskId}/dependencies
GET    /api/tasks/{taskId}/blocked-reasons
GET    /api/tasks/{taskId}/impact
```

Completion criteria:

1. Cross-project dependency returns `400 CROSS_PROJECT_DEPENDENCY`.
2. Cycle detection still works.
3. Impact range stays inside the project graph.

## 6. Phase 3: Project Members

Goal:

```txt
Represent users in the graph as project members.
```

Graph:

```txt
(:UserRef)-[:MEMBER_OF {role}]->(:Project)
```

APIs:

```txt
GET    /api/projects/{projectId}/members
POST   /api/projects/{projectId}/members
PATCH  /api/projects/{projectId}/members/{userId}/role
DELETE /api/projects/{projectId}/members/{userId}
```

Completion criteria:

1. Members can be added.
2. Member roles can be changed.
3. Last owner removal is rejected.

## 7. Phase 4: Authorization Rules

Goal:

```txt
Use project roles to protect APIs.
```

Roles:

```txt
OWNER
MAINTAINER
MEMBER
VIEWER
```

Completion criteria:

1. Viewer can read but cannot mutate.
2. Member can create/update tasks and comments.
3. Maintainer can manage members.
4. Owner can manage project-level settings and roles.

## 8. Phase 5: MySQL Users

Goal:

```txt
Add durable user accounts.
```

MySQL tables:

```txt
users
roles
user_roles
```

Neo4j sync:

```txt
(:UserRef {id, displayName})
```

Completion criteria:

1. Users exist in MySQL.
2. UserRef exists in Neo4j.
3. UserRef can be recreated if missing.

## 9. Phase 6: Authentication

Goal:

```txt
Add login and authenticated API access.
```

APIs:

```txt
POST /api/auth/signup
POST /api/auth/login
POST /api/auth/logout
POST /api/auth/refresh
GET  /api/auth/me
```

Storage:

```txt
MySQL: user and password hash
Redis: refresh token/session state
```

Completion criteria:

1. User can signup.
2. User can login.
3. Protected APIs require access token.
4. Refresh token can be revoked.

## 10. Phase 7: Comments

Goal:

```txt
Add task comments.
```

Storage:

```txt
MySQL comments table
```

APIs:

```txt
POST   /api/tasks/{taskId}/comments
GET    /api/tasks/{taskId}/comments
PATCH  /api/comments/{commentId}
DELETE /api/comments/{commentId}
```

Completion criteria:

1. Project members can comment.
2. Comments are paginated.
3. Comments are soft deleted.

## 11. Phase 8: Audit Logs

Goal:

```txt
Record important changes.
```

Events:

1. Project created
2. Member added
3. Member role changed
4. Task status changed
5. Dependency added or removed
6. Comment deleted

Completion criteria:

1. Audit logs are written to MySQL.
2. Failed audit logging does not break core graph operations in early versions.

## 12. Phase 9: Redis Production Features

Goal:

```txt
Use Redis for temporary state.
```

Features:

1. Refresh token allowlist or denylist
2. Login rate limit
3. Notification counters
4. Short-lived project/task cache if needed

Completion criteria:

1. Redis keys have naming conventions.
2. TTL is defined for every temporary key.
3. No durable business truth exists only in Redis.

## 13. Stop Conditions

Do not start the next phase if:

1. Current phase has no tests.
2. Current phase has unclear ownership between Neo4j and MySQL.
3. API contract is not documented.
4. Manual Postman check fails.
