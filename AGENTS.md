# AGENTS.md

## Project

TaskGraph is a dependency-aware task management application for learning graph structures through a realistic product idea.

The product direction is:

```txt
Use task dependencies as a graph to identify blockers, impact, and structurally important tasks.
```

Core idea:

```txt
Task dependency graph -> available tasks, blocked reasons, impact range, graph importance
```

## Current Product Positioning

TaskGraph is not just a task CRUD app.

It should emphasize:

1. Dependency visibility
2. Cycle prevention
3. Available task calculation
4. Blocked reason analysis
5. Impact range analysis
6. Graph-derived task importance

Important distinction:

```txt
manualPriority = priority set by a human
graphImportance = importance calculated from dependency structure
```

## Current Architecture Direction

Use a hybrid architecture, but keep Neo4j focused.

Recommended production-like split:

```txt
MySQL:
  users
  projects
  project_members
  tasks
  comments
  roles
  audit_logs

Neo4j:
  TaskRef
  DEPENDS_ON

Redis:
  sessions
  refresh token state
  rate limits
  notification counters
```

Important:

```txt
MySQL is the source of truth for normal business records.
Neo4j is the graph read model for task dependency traversal.
Redis is temporary state only.
```

Earlier docs may mention a heavier Neo4j model with Project, UserRef, MEMBER_OF, and ASSIGNED_TO. Treat that as a graph-heavy alternative, not the preferred production direction. The preferred direction is:

```txt
RDB core + Neo4j dependency graph + Redis temporary state
```

## Delete Policy

Use a simple soft-delete policy for business resources:

```txt
User: soft delete
Project: soft delete
Task: soft delete
Comment: soft delete
```

Relationship and temporary state:

```txt
DEPENDS_ON: hard delete
Session / token / rate limit: TTL or delete
```

Soft-delete fields:

```txt
Neo4j: deletedAt
MySQL: deleted_at
API JSON: deletedAt
```

Normal read queries should exclude soft-deleted records.

## Current Implemented Backend

There is already a Spring Boot backend in:

```txt
backend/
```

Implemented MVP APIs:

```txt
POST   /api/tasks
GET    /api/tasks
GET    /api/tasks/{taskId}
PATCH  /api/tasks/{taskId}/status
POST   /api/tasks/{taskId}/dependencies/{dependencyId}
DELETE /api/tasks/{taskId}/dependencies/{dependencyId}
GET    /api/tasks/available
GET    /api/tasks/{taskId}/blocked-reasons
GET    /api/tasks/{taskId}/impact
```

Current backend still uses Neo4j as the main store for `Task`. Future production-like work should migrate toward:

```txt
MySQL task source of truth + Neo4j TaskRef dependency read model
```

Do not make that migration casually. Plan it first.

## Current Test Coverage

Service unit tests exist:

```txt
backend/src/test/java/com/example/taskgraph/service/TaskServiceTest.java
```

They cover:

1. Task creation
2. Status update
3. Missing task
4. Dependency creation
5. Missing task dependency error
6. Self-dependency rejection
7. Cycle rejection
8. Available tasks mapping
9. Blocked reasons mapping
10. Impact range mapping

Run tests from:

```bash
cd backend
mvn test
```

From repository root:

```bash
mvn -f backend/pom.xml test
```

## Local Development

Project root:

```txt
/Users/horiuchishoya/Projects/Personal/taskgraph
```

Start Neo4j:

```bash
docker compose up -d
```

Neo4j Browser:

```txt
http://localhost:7474
username: neo4j
password: password
```

Run backend:

```bash
cd backend
mvn spring-boot:run
```

Backend URL:

```txt
http://localhost:8080
```

Reset Neo4j sample data:

```bash
docker exec -i taskgraph-neo4j cypher-shell -u neo4j -p password < cypher/99_cleanup.cypher
```

## Important Existing Docs

Read these first:

```txt
docs/product-overview.md
docs/storage-overview-and-delete-policy.md
docs/production-like-data-model.md
docs/production-like-api-design.md
docs/production-implementation-roadmap.md
docs/authorization-design.md
docs/hybrid-consistency-design.md
docs/test-strategy.md
```

For the original MVP:

```txt
docs/graph-data-model-plan.md
docs/api-and-data-model.md
docs/implementation-plan.md
```

## Key Design Decisions

### Dependency Direction

```txt
dependent task -[:DEPENDS_ON]-> prerequisite task
```

Example:

```txt
API Implementation -[:DEPENDS_ON]-> DB Design
```

Meaning:

```txt
API Implementation cannot progress until DB Design is done.
```

### Graph Importance

Initial graph importance can be:

```txt
graphImportance = impactCount
```

Where:

```txt
impactCount = number of tasks directly or indirectly depending on this task
```

Example Cypher:

```cypher
MATCH (task:TaskRef)
OPTIONAL MATCH (affected:TaskRef)-[:DEPENDS_ON*]->(task)
RETURN task.id, count(DISTINCT affected) AS impactCount
ORDER BY impactCount DESC
```

### Future API Candidate

Add:

```txt
GET /api/projects/{projectId}/tasks/importance
```

Response shape:

```json
[
  {
    "taskId": "task_db",
    "title": "DB Design",
    "manualPriority": "MEDIUM",
    "impactCount": 4,
    "graphImportance": 4
  }
]
```

## Recommended Next Work

Before adding auth or Redis, implement graph importance in the current MVP.

Recommended next steps:

1. Add Cypher script for task importance.
2. Add repository query for impact count per task.
3. Add API endpoint for importance ranking.
4. Add Service unit tests.
5. Add Postman manual check.

Suggested MVP endpoint:

```txt
GET /api/tasks/importance
```

Suggested later production endpoint:

```txt
GET /api/projects/{projectId}/tasks/importance
```

## Engineering Guidelines

Follow the existing Spring Boot layer split:

```txt
controller  = API entrypoint
service     = business rules
repository  = database / Cypher / SQL
domain      = persisted shape
dto         = API request / response shape
exception   = error shape
```

Keep decisions in Service.

Keep Cypher in Repository.

Keep request/response shapes in DTOs.

Do not put graph logic in Controller.

## Caution

Do not expand Neo4j ownership without a reason.

The preferred long-term architecture is not:

```txt
Neo4j owns everything
```

The preferred long-term architecture is:

```txt
RDB owns core records
Neo4j owns task dependency traversal
Redis owns temporary state
```

The purpose of Neo4j in this project is to make dependency analysis and graph-derived importance clear.

