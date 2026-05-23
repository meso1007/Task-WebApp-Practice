# TaskGraph API and Data Model Design

## 1. Purpose

TaskGraph is a hands-on project for learning graph structures through a task dependency application.

Core mapping:

```txt
Task = Node
Dependency = Relationship
```

Dependency direction:

```txt
A -[:DEPENDS_ON]-> B
```

Meaning:

```txt
A depends on B.
B must be completed before A can start or progress.
```

## 2. MVP Scope

The MVP should support:

1. Create tasks
2. List tasks
3. Get a task by id
4. Update task status
5. Add task dependency
6. Delete task dependency
7. Reject self-dependency
8. Reject cyclic dependency
9. Get available tasks
10. Get blocked reasons
11. Get impact range

Out of scope for the first version:

1. User authentication
2. Teams or workspaces
3. Due dates
4. Tags
5. Priority
6. Full graph visualization

## 3. Domain Model

### Task

| Field | Type | Required | Description |
| --- | --- | --- | --- |
| id | string | yes | Unique task id |
| title | string | yes | Task title |
| description | string | no | Task description |
| status | enum | yes | `TODO`, `IN_PROGRESS`, `DONE` |
| createdAt | datetime | yes | Created timestamp |
| updatedAt | datetime | yes | Updated timestamp |

### TaskStatus

```txt
TODO
IN_PROGRESS
DONE
```

### Dependency

Neo4j relationship:

```txt
(:Task)-[:DEPENDS_ON]->(:Task)
```

| From | Relationship | To | Meaning |
| --- | --- | --- | --- |
| Task A | DEPENDS_ON | Task B | A cannot progress until B is done |

## 4. Graph Data Model

```mermaid
flowchart RL
  release["Release"]
  testing["Testing"]
  frontend["Frontend Implementation"]
  api["API Implementation"]
  db["DB Design"]

  release -->|DEPENDS_ON| testing
  testing -->|DEPENDS_ON| frontend
  testing -->|DEPENDS_ON| api
  frontend -->|DEPENDS_ON| api
  api -->|DEPENDS_ON| db
```

Important reading:

```txt
The arrow points to the prerequisite task.
```

So this:

```txt
API Implementation --> DB Design
```

means:

```txt
API Implementation depends on DB Design.
```

## 5. ER Diagram View

Neo4j is not relational, but this ER diagram helps compare the same model with an RDB design.

```mermaid
erDiagram
  TASK {
    string id PK
    string title
    string description
    string status
    datetime created_at
    datetime updated_at
  }

  TASK_DEPENDENCY {
    string task_id FK
    string dependency_id FK
    datetime created_at
  }

  TASK ||--o{ TASK_DEPENDENCY : "has dependencies"
  TASK ||--o{ TASK_DEPENDENCY : "is dependency of"
```

Relational interpretation:

| Table | Role |
| --- | --- |
| `TASK` | Stores task records |
| `TASK_DEPENDENCY` | Join table for directed dependencies |

Example row:

| task_id | dependency_id | Meaning |
| --- | --- | --- |
| `api-implementation` | `db-design` | API Implementation depends on DB Design |

Neo4j equivalent:

```cypher
(:Task {id: "api-implementation"})-[:DEPENDS_ON]->(:Task {id: "db-design"})
```

## 6. API Design

Base path:

```txt
/api/tasks
```

### 6.1 Create Task

```http
POST /api/tasks
```

Request:

```json
{
  "title": "API Implementation",
  "description": "Implement task APIs with Spring Boot"
}
```

Response `201 Created`:

```json
{
  "id": "task_01hxyz",
  "title": "API Implementation",
  "description": "Implement task APIs with Spring Boot",
  "status": "TODO",
  "createdAt": "2026-05-23T10:00:00Z",
  "updatedAt": "2026-05-23T10:00:00Z"
}
```

Validation:

| Field | Rule |
| --- | --- |
| title | required, 1-100 chars |
| description | optional, max 1000 chars |

### 6.2 Get All Tasks

```http
GET /api/tasks
```

Response `200 OK`:

```json
[
  {
    "id": "task_01hxyz",
    "title": "API Implementation",
    "description": "Implement task APIs with Spring Boot",
    "status": "TODO",
    "createdAt": "2026-05-23T10:00:00Z",
    "updatedAt": "2026-05-23T10:00:00Z"
  }
]
```

### 6.3 Get Task By ID

```http
GET /api/tasks/{taskId}
```

Response `200 OK`:

```json
{
  "id": "task_01hxyz",
  "title": "API Implementation",
  "description": "Implement task APIs with Spring Boot",
  "status": "TODO",
  "createdAt": "2026-05-23T10:00:00Z",
  "updatedAt": "2026-05-23T10:00:00Z"
}
```

Error:

```json
{
  "code": "TASK_NOT_FOUND",
  "message": "Task not found"
}
```

### 6.4 Update Task Status

```http
PATCH /api/tasks/{taskId}/status
```

Request:

```json
{
  "status": "DONE"
}
```

Response `200 OK`:

```json
{
  "id": "task_01hxyz",
  "title": "API Implementation",
  "description": "Implement task APIs with Spring Boot",
  "status": "DONE",
  "createdAt": "2026-05-23T10:00:00Z",
  "updatedAt": "2026-05-23T11:00:00Z"
}
```

Validation:

| Field | Rule |
| --- | --- |
| status | must be `TODO`, `IN_PROGRESS`, or `DONE` |

### 6.5 Add Dependency

```http
POST /api/tasks/{taskId}/dependencies/{dependencyId}
```

Meaning:

```txt
Task {taskId} depends on Task {dependencyId}
```

Response `204 No Content`

Rules:

1. `taskId` must exist
2. `dependencyId` must exist
3. `taskId` and `dependencyId` must be different
4. Adding the dependency must not create a cycle
5. Duplicate dependency creation should be idempotent

Example:

```http
POST /api/tasks/api-implementation/dependencies/db-design
```

Meaning:

```txt
API Implementation depends on DB Design.
```

### 6.6 Delete Dependency

```http
DELETE /api/tasks/{taskId}/dependencies/{dependencyId}
```

Response `204 No Content`

Meaning:

```txt
Remove "task depends on dependency".
```

Deletion should be idempotent. If both tasks exist but the relationship does not exist, return `204 No Content`.

### 6.7 Get Available Tasks

```http
GET /api/tasks/available
```

Available task condition:

```txt
task.status != DONE
AND all direct dependencies are DONE
```

Response `200 OK`:

```json
[
  {
    "id": "task_01hxyz",
    "title": "API Implementation",
    "description": "Implement task APIs with Spring Boot",
    "status": "TODO",
    "createdAt": "2026-05-23T10:00:00Z",
    "updatedAt": "2026-05-23T10:00:00Z"
  }
]
```

### 6.8 Get Blocked Reasons

```http
GET /api/tasks/{taskId}/blocked-reasons
```

Returns unfinished direct dependencies that block the selected task.

Response `200 OK`:

```json
[
  {
    "id": "db-design",
    "title": "DB Design",
    "description": "Design Neo4j task schema",
    "status": "TODO",
    "createdAt": "2026-05-23T09:00:00Z",
    "updatedAt": "2026-05-23T09:00:00Z"
  }
]
```

### 6.9 Get Impact Range

```http
GET /api/tasks/{taskId}/impact
```

Returns tasks that directly or indirectly depend on the selected task.

Response `200 OK`:

```json
[
  {
    "id": "api-implementation",
    "title": "API Implementation",
    "description": "Implement task APIs with Spring Boot",
    "status": "TODO",
    "createdAt": "2026-05-23T10:00:00Z",
    "updatedAt": "2026-05-23T10:00:00Z"
  },
  {
    "id": "testing",
    "title": "Testing",
    "description": "Test task dependency rules",
    "status": "TODO",
    "createdAt": "2026-05-23T12:00:00Z",
    "updatedAt": "2026-05-23T12:00:00Z"
  }
]
```

## 7. API Summary

| Method | Path | Description |
| --- | --- | --- |
| POST | `/api/tasks` | Create a task |
| GET | `/api/tasks` | Get all tasks |
| GET | `/api/tasks/{taskId}` | Get a task |
| PATCH | `/api/tasks/{taskId}/status` | Update task status |
| POST | `/api/tasks/{taskId}/dependencies/{dependencyId}` | Add dependency |
| DELETE | `/api/tasks/{taskId}/dependencies/{dependencyId}` | Delete dependency |
| GET | `/api/tasks/available` | Get available tasks |
| GET | `/api/tasks/{taskId}/blocked-reasons` | Get unfinished dependencies |
| GET | `/api/tasks/{taskId}/impact` | Get affected tasks |

## 8. Error Response

Common format:

```json
{
  "code": "TASK_NOT_FOUND",
  "message": "Task not found"
}
```

| HTTP Status | Code | Message |
| --- | --- | --- |
| 400 | `VALIDATION_ERROR` | Request validation failed |
| 400 | `SELF_DEPENDENCY` | Task cannot depend on itself |
| 400 | `CYCLIC_DEPENDENCY` | This dependency creates a cycle |
| 404 | `TASK_NOT_FOUND` | Task not found |
| 500 | `INTERNAL_ERROR` | Internal server error |

## 9. Core Cypher Queries

### 9.1 Create Dependency

```cypher
MATCH (task:Task {id: $taskId})
MATCH (dependency:Task {id: $dependencyId})
MERGE (task)-[:DEPENDS_ON]->(dependency)
```

### 9.2 Check Cycle

Before adding:

```txt
task -[:DEPENDS_ON]-> dependency
```

check whether:

```txt
dependency -[:DEPENDS_ON*]-> task
```

already exists.

```cypher
MATCH (task:Task {id: $taskId})
MATCH (dependency:Task {id: $dependencyId})
RETURN EXISTS {
  MATCH (dependency)-[:DEPENDS_ON*]->(task)
} AS wouldCreateCycle
```

### 9.3 Available Tasks

```cypher
MATCH (task:Task)
WHERE task.status <> "DONE"
AND NOT EXISTS {
  MATCH (task)-[:DEPENDS_ON]->(dependency:Task)
  WHERE dependency.status <> "DONE"
}
RETURN task
```

### 9.4 Blocked Reasons

```cypher
MATCH (:Task {id: $taskId})-[:DEPENDS_ON]->(dependency:Task)
WHERE dependency.status <> "DONE"
RETURN dependency
```

### 9.5 Impact Range

```cypher
MATCH (affected:Task)-[:DEPENDS_ON*]->(:Task {id: $taskId})
RETURN DISTINCT affected
```

## 10. Learning Checkpoints

| Feature | Graph concept |
| --- | --- |
| Add dependency | Directed relationship |
| Available tasks | Filtering by adjacent nodes |
| Blocked reasons | Direct outgoing traversal |
| Impact range | Reverse variable-length traversal |
| Cycle detection | Path existence check |

