# Production-Like Data Model Plan

## 1. Purpose

This document expands TaskGraph from a graph-learning MVP into a more realistic task management system.

The goal is to understand what the database design looks like when the app has:

1. User authentication
2. Roles
3. Projects
4. Project members
5. Tasks broken down under projects
6. Task dependencies
7. Comments
8. Hybrid storage with Neo4j, RDB, and Redis

## 2. Design Direction

Do not force everything into Neo4j.

Use each database where it is strongest:

| Data | Best fit | Reason |
| --- | --- | --- |
| Task dependencies | Neo4j | Graph traversal, impact range, cycle detection |
| Project membership graph | Neo4j or RDB | Neo4j if relationship queries matter, RDB if mostly CRUD |
| User authentication | RDB | Unique constraints, transactions, predictable lookup |
| Role definitions | RDB | Small normalized reference data |
| Session / refresh token cache | Redis | TTL, fast lookup, invalidation |
| Comments | RDB | Append-style records, pagination, auditability |
| Notifications / counters | Redis | Fast ephemeral state |

Recommended hybrid:

```txt
MySQL: users, auth, roles, comments, audit records
Neo4j: projects, tasks, dependencies, membership relationships
Redis: sessions, refresh-token allowlist/denylist, rate limits, notification counters
```

Delete policy:

```txt
User, Project, Task, and Comment use soft delete.
Graph relationships such as DEPENDS_ON and ASSIGNED_TO can be physically deleted.
Redis temporary keys use TTL or physical deletion.
```

## 3. High-Level Architecture

```mermaid
flowchart LR
  client["Client / Frontend"]
  api["Spring Boot API"]
  pg["MySQL"]
  neo["Neo4j"]
  redis["Redis"]

  client --> api
  api --> pg
  api --> neo
  api --> redis
```

Backend rule:

```txt
Service layer coordinates multiple stores.
Repository layer talks to one store each.
```

Example:

```txt
ProjectService
  -> UserRepository, RoleRepository in MySQL
  -> ProjectGraphRepository in Neo4j
  -> RedisSessionRepository in Redis
```

## 4. Core Domain

### User

Represents a real account.

Store in MySQL.

```txt
User
  id
  email
  passwordHash
  displayName
  status
  createdAt
  updatedAt
```

Why RDB:

1. Email uniqueness
2. Password hash storage
3. Login lookup
4. Account status checks
5. Transactional updates

### Role

There are two useful role scopes:

```txt
Global role
Project role
```

Global role examples:

```txt
ADMIN
USER
```

Project role examples:

```txt
OWNER
MAINTAINER
MEMBER
VIEWER
```

Recommended:

```txt
Global roles in MySQL
Project roles as membership relationship properties in Neo4j
```

### Project

Represents a work container.

Store in Neo4j if project-task-member traversal matters.

```txt
(:Project {
  id,
  name,
  description,
  status,
  deletedAt,
  createdAt,
  updatedAt
})
```

### Task

Task belongs to a project and can depend on other tasks.

Store in Neo4j.

```txt
(:Task {
  id,
  title,
  description,
  status,
  priority,
  assigneeUserId,
  createdByUserId,
  dueDate,
  deletedAt,
  createdAt,
  updatedAt
})
```

Task dependencies stay in Neo4j:

```txt
(:Task)-[:DEPENDS_ON]->(:Task)
```

### Comment

Store in MySQL.

```txt
Comment
  id
  taskId
  authorUserId
  body
  createdAt
  updatedAt
  deletedAt
```

Why RDB:

1. Easy pagination
2. Audit-friendly
3. Simple ownership checks
4. Not usually graph-traversed

## 5. Neo4j Graph Model

### Nodes

```txt
(:Project)
(:Task)
(:UserRef)
```

`UserRef` is not the full auth user record. It is a graph reference to a MySQL user.

```txt
(:UserRef {
  id,
  displayName
})
```

Why use `UserRef`:

1. Neo4j can traverse project membership and assignments
2. MySQL remains the source of truth for authentication
3. The graph can answer project collaboration questions

### Relationships

```txt
(:UserRef)-[:MEMBER_OF {role, joinedAt}]->(:Project)
(:Project)-[:HAS_TASK]->(:Task)
(:Task)-[:DEPENDS_ON]->(:Task)
(:UserRef)-[:ASSIGNED_TO]->(:Task)
(:UserRef)-[:CREATED]->(:Task)
```

### Graph Diagram

```mermaid
flowchart RL
  user["UserRef"]
  project["Project"]
  taskA["Task: API Implementation"]
  taskB["Task: DB Design"]
  taskC["Task: Testing"]

  user -->|MEMBER_OF role=MAINTAINER| project
  project -->|HAS_TASK| taskA
  project -->|HAS_TASK| taskB
  project -->|HAS_TASK| taskC
  taskA -->|DEPENDS_ON| taskB
  taskC -->|DEPENDS_ON| taskA
  user -->|ASSIGNED_TO| taskA
```

## 6. RDB Model

Use MySQL for authentication, comments, and audit-style data.

```mermaid
erDiagram
  USERS {
    uuid id PK
    string email UK
    string password_hash
    string display_name
    string status
    datetime created_at
    datetime updated_at
  }

  ROLES {
    uuid id PK
    string name UK
  }

  USER_ROLES {
    uuid user_id FK
    uuid role_id FK
  }

  COMMENTS {
    uuid id PK
    string task_id
    uuid author_user_id FK
    text body
    datetime created_at
    datetime updated_at
    datetime deleted_at
  }

  AUDIT_LOGS {
    uuid id PK
    uuid actor_user_id FK
    string action
    string target_type
    string target_id
    json metadata
    datetime created_at
  }

  USERS ||--o{ USER_ROLES : has
  ROLES ||--o{ USER_ROLES : assigned
  USERS ||--o{ COMMENTS : writes
  USERS ||--o{ AUDIT_LOGS : performs
```

Important:

```txt
COMMENTS.task_id references Neo4j Task.id logically, not with a database-level foreign key.
```

In a hybrid database system, cross-database references are enforced by application logic.

## 7. Redis Model

Use Redis for temporary and fast-changing data.

### Session

```txt
session:{sessionId} -> userId
TTL: 7 days
```

### Refresh Token Allowlist

```txt
refresh:{tokenId} -> userId
TTL: 30 days
```

### Rate Limit

```txt
rate-limit:login:{ip} -> count
TTL: 1 minute
```

### Notification Counter

```txt
notification-count:{userId} -> integer
```

Do not store durable business truth only in Redis.

## 8. Expanded Graph Questions

With this model, the app can answer more realistic questions.

### 8.1 What tasks are available in a project?

```cypher
MATCH (:Project {id: $projectId})-[:HAS_TASK]->(task:Task)
WHERE task.status <> "DONE"
AND NOT EXISTS {
  MATCH (task)-[:DEPENDS_ON]->(dependency:Task)
  WHERE dependency.status <> "DONE"
}
RETURN task
ORDER BY task.createdAt
```

### 8.2 What tasks are blocked in a project?

```cypher
MATCH (:Project {id: $projectId})-[:HAS_TASK]->(task:Task)
WHERE task.status <> "DONE"
AND EXISTS {
  MATCH (task)-[:DEPENDS_ON]->(dependency:Task)
  WHERE dependency.status <> "DONE"
}
RETURN task
ORDER BY task.createdAt
```

### 8.3 Why is a task blocked?

```cypher
MATCH (:Task {id: $taskId})-[:DEPENDS_ON]->(dependency:Task)
WHERE dependency.status <> "DONE"
RETURN dependency
ORDER BY dependency.createdAt
```

### 8.4 What is impacted if this task changes?

```cypher
MATCH (affected:Task)-[:DEPENDS_ON*]->(:Task {id: $taskId})
RETURN DISTINCT affected
ORDER BY affected.createdAt
```

### 8.5 What tasks is a user responsible for in a project?

```cypher
MATCH (:UserRef {id: $userId})-[:ASSIGNED_TO]->(task:Task)<-[:HAS_TASK]-(:Project {id: $projectId})
RETURN task
ORDER BY task.createdAt
```

### 8.6 Who can access this project?

```cypher
MATCH (user:UserRef)-[membership:MEMBER_OF]->(:Project {id: $projectId})
RETURN user, membership.role
ORDER BY user.displayName
```

## 9. Expanded API Design

### Auth

```txt
POST /api/auth/signup
POST /api/auth/login
POST /api/auth/logout
POST /api/auth/refresh
GET  /api/auth/me
```

### Projects

```txt
POST   /api/projects
GET    /api/projects
GET    /api/projects/{projectId}
PATCH  /api/projects/{projectId}
DELETE /api/projects/{projectId}
```

### Project Members

```txt
GET    /api/projects/{projectId}/members
POST   /api/projects/{projectId}/members
PATCH  /api/projects/{projectId}/members/{userId}/role
DELETE /api/projects/{projectId}/members/{userId}
```

### Tasks

```txt
POST   /api/projects/{projectId}/tasks
GET    /api/projects/{projectId}/tasks
GET    /api/tasks/{taskId}
PATCH  /api/tasks/{taskId}
PATCH  /api/tasks/{taskId}/status
DELETE /api/tasks/{taskId}
```

### Dependencies

```txt
POST   /api/tasks/{taskId}/dependencies/{dependencyId}
DELETE /api/tasks/{taskId}/dependencies/{dependencyId}
GET    /api/tasks/{taskId}/blocked-reasons
GET    /api/tasks/{taskId}/impact
GET    /api/projects/{projectId}/tasks/available
```

### Comments

```txt
POST   /api/tasks/{taskId}/comments
GET    /api/tasks/{taskId}/comments
PATCH  /api/comments/{commentId}
DELETE /api/comments/{commentId}
```

## 10. Service Boundary Plan

Recommended services:

```txt
AuthService
UserService
ProjectService
ProjectMemberService
TaskService
TaskDependencyService
CommentService
```

Repository split:

```txt
MySQLUserRepository
MySQLRoleRepository
MySQLProjectRepository
MySQLProjectMemberRepository
MySQLTaskRepository
MySQLCommentRepository
MySQLAuditLogRepository
Neo4jTaskDependencyRepository
RedisSessionRepository
RedisRateLimitRepository
```

Important rule:

```txt
Do not make one giant repository that talks to all databases.
```

Each repository should own one storage technology.

## 11. Transaction Strategy

Hybrid databases make transactions more complex.

Simple rule:

```txt
Use one database as the source of truth per use case.
```

Examples:

### User Signup

Source of truth:

```txt
MySQL
```

Steps:

1. Create user in MySQL
2. Create session or refresh state later during login
3. No Neo4j write is required for signup

### Create Project

Source of truth:

```txt
MySQL
```

Steps:

1. Validate user from MySQL
2. Create Project in MySQL
3. Create OWNER project_members row in MySQL
4. Write audit log in MySQL

### Create Comment

Source of truth:

```txt
MySQL
```

Steps:

1. Check task access via MySQL project membership
2. Insert comment in MySQL
3. Optionally increment notification counter in Redis

## 12. Tradeoffs

### Why not put everything in Neo4j?

Neo4j is excellent for relationship traversal, but authentication and comments are usually simpler and safer in RDB.

Authentication needs:

1. Unique email
2. Password hash
3. Login lookup
4. Account lock state
5. Durable transactional updates

RDB fits this well.

### Why not put everything in MySQL?

Task dependency logic becomes harder as the graph grows.

Neo4j is better for:

1. Transitive impact range
2. Cycle detection
3. Dependency path exploration
4. Project collaboration graph
5. Graph visualization data

### Why Redis?

Redis is useful for temporary state:

1. Session TTL
2. Refresh token invalidation
3. Rate limiting
4. Notification counters
5. Short-lived cache

Redis should not be the only durable store for important business data.

## 13. Recommended Evolution Path

Do not implement all of this at once.

Recommended order:

1. Add MySQL projects, project_members, and tasks
2. Add project-scoped task APIs
3. Add Neo4j TaskRef and DEPENDS_ON graph
4. Add graph importance calculation
5. Add MySQL users and auth
6. Add project role checks
7. Add comments in MySQL
8. Add Redis sessions or refresh-token storage
9. Add audit logs
10. Add integration tests across stores

## 14. Minimal Next Step

The best next implementation step is:

```txt
Add Project and project-scoped Task support in MySQL.
```

Why:

1. It makes the app production-like without overloading Neo4j.
2. It keeps authentication complexity out for one more step.
3. It makes task APIs more realistic.
4. It prepares for project members and authorization later.

Minimal MySQL change:

```txt
projects
project_members
tasks
```

Minimal API change:

```txt
POST /api/projects
GET  /api/projects
POST /api/projects/{projectId}/tasks
GET  /api/projects/{projectId}/tasks
GET  /api/projects/{projectId}/tasks/available
```
