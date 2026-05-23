# TaskGraph Implementation Plan

## 1. Direction

This project should be built as a graph-learning project first, then as a web application.

Recommended order:

```txt
Graph model -> Cypher hands-on -> Spring Boot backend -> API tests -> Nuxt frontend
```

Do not start with UI. The core learning value is in the graph model and graph queries.

## 2. Phase Overview

| Phase | Goal | Output |
| --- | --- | --- |
| Phase 1 | Understand graph model | Cypher scripts |
| Phase 2 | Run Neo4j locally | Docker Compose setup |
| Phase 3 | Build backend skeleton | Spring Boot app |
| Phase 4 | Implement task APIs | Working REST API |
| Phase 5 | Implement graph rules | Dependency, cycle, available tasks |
| Phase 6 | Add tests | JUnit integration tests |
| Phase 7 | Build frontend | Nuxt task UI |
| Phase 8 | Add graph visualization | Optional Vue Flow view |

## 3. Phase 1: Cypher Hands-On

Goal:

```txt
Learn graph behavior directly in Neo4j before hiding it behind Java code.
```

Create files:

```txt
cypher/
  01_constraints.cypher
  02_seed_tasks.cypher
  03_create_dependencies.cypher
  04_available_tasks.cypher
  05_blocked_reasons.cypher
  06_impact_range.cypher
  07_cycle_detection.cypher
  99_cleanup.cypher
```

Learning checkpoints:

1. Create `Task` nodes
2. Create `DEPENDS_ON` relationships
3. Query direct dependencies
4. Query reverse dependencies
5. Query variable-length paths
6. Detect cycles
7. Calculate available tasks

Completion criteria:

```txt
The sample graph can be created and queried from Neo4j Browser.
```

## 4. Phase 2: Neo4j Local Setup

Goal:

```txt
Run Neo4j with Docker Compose.
```

Create:

```txt
docker-compose.yml
```

Service:

```txt
neo4j
```

Ports:

```txt
7474 -> Neo4j Browser
7687 -> Bolt driver
```

Credentials for local development:

```txt
username: neo4j
password: password
```

Completion criteria:

1. `docker compose up -d` starts Neo4j
2. `http://localhost:7474` opens Neo4j Browser
3. Cypher scripts from Phase 1 work

## 5. Phase 3: Spring Boot Backend Skeleton

Goal:

```txt
Create a small Spring Boot project connected to Neo4j.
```

Backend structure:

```txt
backend/
  pom.xml
  src/main/java/com/example/taskgraph/
    TaskGraphApplication.java
    domain/
    repository/
    service/
    controller/
    dto/
    exception/
  src/main/resources/
    application.yml
```

Dependencies:

```txt
Spring Web
Spring Data Neo4j
Validation
Spring Boot Test
```

Completion criteria:

1. Backend starts locally
2. Backend connects to Neo4j
3. Health check or simple task endpoint responds

## 6. Phase 4: Basic Task APIs

Goal:

```txt
Implement task CRUD basics without dependency logic first.
```

Implement:

1. Create task
2. Get all tasks
3. Get task by id
4. Update task status

Files:

```txt
domain/Task.java
domain/TaskStatus.java
repository/TaskRepository.java
service/TaskService.java
controller/TaskController.java
dto/CreateTaskRequest.java
dto/UpdateTaskStatusRequest.java
dto/TaskResponse.java
```

Completion criteria:

1. `POST /api/tasks` creates a node
2. `GET /api/tasks` returns nodes
3. `PATCH /api/tasks/{taskId}/status` updates status

## 7. Phase 5: Graph Rules

Goal:

```txt
Implement dependency behavior and graph-specific logic.
```

Implement:

1. Add dependency
2. Delete dependency
3. Reject self-dependency
4. Reject cyclic dependency
5. Get available tasks
6. Get blocked reasons
7. Get impact range

Repository should contain Cypher queries.

Service should contain business decisions:

```txt
Does task exist?
Is this self-dependency?
Would this create a cycle?
Should this request be rejected?
```

Completion criteria:

1. `POST /api/tasks/{taskId}/dependencies/{dependencyId}` creates `DEPENDS_ON`
2. Self-dependency returns `400`
3. Cyclic dependency returns `400`
4. Available tasks match Neo4j Browser results
5. Blocked reasons match Neo4j Browser results
6. Impact range match Neo4j Browser results

## 8. Phase 6: Tests

Goal:

```txt
Use tests to prove graph rules.
```

Test cases:

1. Create a task successfully
2. Add dependency successfully
3. Reject self-dependency
4. Reject cyclic dependency
5. Return available tasks correctly
6. Return blocked reasons correctly
7. Return impact range correctly

Recommended approach:

```txt
Use integration tests against Neo4j when possible.
```

Completion criteria:

```txt
mvn test passes.
```

## 9. Phase 7: Nuxt Frontend

Goal:

```txt
Create a simple UI for using the task graph.
```

Screens:

1. Task list
2. Task creation form
3. Status update control
4. Dependency creation form
5. Available tasks panel
6. Blocked reasons panel
7. Impact range panel

Frontend should not implement graph logic. It should call the backend API.

Completion criteria:

1. User can create tasks from UI
2. User can add dependencies from UI
3. User can see available tasks
4. User can see blocked reasons and impact range

## 10. Phase 8: Optional Graph Visualization

Goal:

```txt
Visualize the task dependency graph.
```

Possible library:

```txt
Vue Flow
```

Visualization rule:

```txt
The graph must use the same direction as the data model.
```

That means:

```txt
dependent task -> prerequisite task
```

Completion criteria:

1. Tasks appear as nodes
2. Dependencies appear as directed edges
3. Direction matches `DEPENDS_ON`

## 11. Recommended Commit Order

1. Add design documents
2. Add Cypher hands-on scripts
3. Add Docker Compose for Neo4j
4. Add Spring Boot skeleton
5. Add basic task APIs
6. Add dependency APIs
7. Add graph rule tests
8. Add frontend
9. Add graph visualization

## 12. Implementation Rules

Keep the MVP small.

Do not add these until the core graph behavior works:

1. Authentication
2. Workspaces
3. Tags
4. Priority
5. Due dates
6. Complex architecture
7. Event systems
8. AI features

Code ownership rule:

| Concern | Location |
| --- | --- |
| HTTP request handling | Controller |
| Business decisions | Service |
| Cypher queries | Repository |
| Data shape | DTO |
| Graph persistence | Domain and Repository |

## 13. Next Action

Start with Phase 1.

Create the Cypher scripts and run them manually in Neo4j Browser.

This makes the graph behavior visible before implementing it in Spring Boot.

