# Storage Overview and Delete Policy

## 1. Purpose

This document summarizes the production-like storage design for TaskGraph.

It answers:

1. What belongs in Neo4j?
2. What belongs in MySQL?
3. What belongs in Redis?
4. Which resources use soft delete?
5. What does the overall data model look like?

## 2. Storage Split

| Area | Store | Reason |
| --- | --- | --- |
| Users | MySQL | Authentication, unique email, durable account state |
| Projects | MySQL | CRUD, ownership, permissions, soft delete |
| Project members | MySQL | Authorization, role checks, constraints |
| Tasks | MySQL | Source of truth for title, status, assignee, due date |
| Global roles | MySQL | Stable normalized reference data |
| Comments | MySQL | Pagination, auditability, append-style data |
| Audit logs | MySQL | Durable history |
| Task dependency graph | Neo4j | Cycle detection, impact range, graph importance |
| Sessions | Redis | TTL-based temporary state |
| Refresh token state | Redis | Fast revocation and expiry |
| Rate limits | Redis | Temporary counters |
| Notification counters | Redis | Fast ephemeral counters |

Simple rule:

```txt
MySQL: source of truth for business records
Neo4j: task dependency graph read model
Redis: temporary state and fast counters
```

## 3. Delete Policy

For this project, use a simple production-like policy:

```txt
Business resources use soft delete.
Relationships and temporary data can be physically deleted.
```

| Resource | Delete type | Fields / behavior |
| --- | --- | --- |
| User | Soft delete | `status = DELETED`, `deletedAt` |
| Project | Soft delete | `status = DELETED`, `deletedAt` |
| Task | Soft delete | `status = DELETED`, `deletedAt` |
| Comment | Soft delete | `deletedAt` |
| DEPENDS_ON relationship | Hard delete | Remove relationship |
| Session | Hard delete or TTL | Redis key expires or is deleted |
| Refresh token | Hard delete or TTL | Redis key expires or is deleted |
| Rate limit | TTL | Redis key expires |

Why this policy:

1. It is simple.
2. Business history is not lost immediately.
3. Lists can hide deleted data with one rule.
4. Dependency relationships remain the current graph shape.
5. Redis remains temporary and rebuildable.

## 4. Soft Delete Rules

### User

```txt
status: ACTIVE / DELETED
deletedAt: nullable datetime
```

When a user is deleted:

1. Keep projects, tasks, comments, and audit logs.
2. Keep `createdByUserId` and `authorUserId`.
3. Hide the user from normal user search.
4. Display deleted users as `Deleted user`.

### Project

```txt
status: ACTIVE / DELETED
deletedAt: nullable datetime
```

When a project is deleted:

1. Hide project from normal project lists.
2. Hide its tasks from normal task lists.
3. Keep MySQL task records.
4. Keep Neo4j TaskRef records marked as deleted or exclude them from traversal.
5. Allow future restore if needed.

### Task

```txt
status: TODO / IN_PROGRESS / DONE / DELETED
deletedAt: nullable datetime
```

When a task is deleted:

1. Hide task from normal task lists.
2. Exclude it from available-task calculation.
3. Exclude it from blocked-reason calculation.
4. Keep comments and audit logs.

### Comment

```txt
deletedAt: nullable datetime
```

When a comment is deleted:

1. Hide body from normal display.
2. Keep metadata for audit/history.

## 5. Overall System Diagram

```mermaid
flowchart LR
  api["Spring Boot API"]

  subgraph neo["Neo4j"]
    taskRef["TaskRef"]
  end

  subgraph pg["MySQL"]
    users["users"]
    roles["roles"]
    userRoles["user_roles"]
    projects["projects"]
    projectMembers["project_members"]
    tasks["tasks"]
    comments["comments"]
    auditLogs["audit_logs"]
  end

  subgraph redis["Redis"]
    sessions["session:{sessionId}"]
    refresh["refresh:{tokenId}"]
    rateLimit["rate-limit:login:{ip}"]
    notify["notification-count:{userId}"]
  end

  api --> neo
  api --> pg
  api --> redis

  users --> userRoles
  roles --> userRoles
  users --> projectMembers
  projects --> projectMembers
  projects --> tasks
  users --> tasks
  tasks --> comments
  users --> comments
  users --> auditLogs
  tasks -. sync .-> taskRef
  taskRef -->|DEPENDS_ON| taskRef
```

## 6. Neo4j Graph Model

```mermaid
flowchart RL
  release["TaskRef<br/>Release"]
  testing["TaskRef<br/>Testing"]
  frontend["TaskRef<br/>Frontend Implementation"]
  api["TaskRef<br/>API Implementation"]
  db["TaskRef<br/>DB Design"]

  release -->|DEPENDS_ON| testing
  testing -->|DEPENDS_ON| api
  testing -->|DEPENDS_ON| frontend
  frontend -->|DEPENDS_ON| api
  api -->|DEPENDS_ON| db
```

Neo4j owns:

```txt
TaskRef nodes
DEPENDS_ON relationships
Cycle detection
Impact range
Graph importance
```

TaskRef is a graph read model copied from MySQL tasks:

```txt
(:TaskRef {
  id,
  projectId,
  status,
  manualPriority,
  deletedAt
})
```

## 7. MySQL ER Diagram

```mermaid
erDiagram
  USERS {
    string id PK
    string email UK
    string password_hash
    string display_name
    string status
    datetime deleted_at
    datetime created_at
    datetime updated_at
  }

  ROLES {
    string id PK
    string name UK
    datetime created_at
    datetime updated_at
  }

  USER_ROLES {
    string user_id FK
    string role_id FK
    datetime created_at
  }

  PROJECTS {
    string id PK
    string name
    string description
    string status
    datetime deleted_at
    datetime created_at
    datetime updated_at
  }

  PROJECT_MEMBERS {
    string project_id FK
    string user_id FK
    string role
    datetime joined_at
    datetime deleted_at
  }

  TASKS {
    string id PK
    string project_id FK
    string title
    text description
    string status
    string manual_priority
    string assignee_user_id FK
    string created_by_user_id FK
    date due_date
    datetime deleted_at
    datetime created_at
    datetime updated_at
  }

  COMMENTS {
    string id PK
    string task_id
    string author_user_id FK
    text body
    datetime deleted_at
    datetime created_at
    datetime updated_at
  }

  AUDIT_LOGS {
    string id PK
    string actor_user_id FK
    string action
    string target_type
    string target_id
    json metadata
    datetime created_at
  }

  USERS ||--o{ USER_ROLES : has
  ROLES ||--o{ USER_ROLES : assigned
  USERS ||--o{ PROJECT_MEMBERS : joins
  PROJECTS ||--o{ PROJECT_MEMBERS : has
  PROJECTS ||--o{ TASKS : contains
  USERS ||--o{ TASKS : assigned
  TASKS ||--o{ COMMENTS : has
  USERS ||--o{ COMMENTS : writes
  USERS ||--o{ AUDIT_LOGS : performs
```

MySQL owns:

```txt
Authentication users
Projects
Project members
Tasks
Global roles
Comments
Audit logs
```

Important:

```txt
tasks.id is copied into Neo4j as TaskRef.id.
MySQL remains the source of truth.
```

## 8. Redis Key Model

```txt
session:{sessionId}
  value: userId
  ttl: 7 days

refresh:{tokenId}
  value: userId
  ttl: 30 days

rate-limit:login:{ip}
  value: count
  ttl: 1 minute

notification-count:{userId}
  value: integer
  ttl: optional / rebuildable
```

Redis owns:

```txt
Temporary state
TTL-based state
Fast counters
```

Redis does not own:

```txt
Durable users
Durable projects
Durable tasks
Durable comments
```

## 9. Query Rules With Soft Delete

Every normal read query must exclude deleted resources.

### Active Projects

```sql
SELECT *
FROM projects
WHERE deleted_at IS NULL;
```

### Active Project Tasks

```sql
SELECT *
FROM tasks
WHERE project_id = ?
  AND deleted_at IS NULL;
```

### Available Tasks

```cypher
MATCH (task:TaskRef {projectId: $projectId})
WHERE task.deletedAt IS NULL
AND task.status <> "DONE"
AND NOT EXISTS {
  MATCH (task)-[:DEPENDS_ON]->(dependency:TaskRef)
  WHERE dependency.deletedAt IS NULL
  AND dependency.status <> "DONE"
}
RETURN task.id
```

### Visible Comments

```sql
SELECT *
FROM comments
WHERE task_id = ?
  AND deleted_at IS NULL
ORDER BY created_at;
```

## 10. Restore Policy

Initial implementation does not need restore APIs.

But soft delete makes restore possible later:

```txt
PATCH /api/projects/{projectId}/restore
PATCH /api/tasks/{taskId}/restore
```

Do not implement restore until it is needed.
