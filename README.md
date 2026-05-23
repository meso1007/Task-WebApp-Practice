# TaskGraph

TaskGraph is a dependency-aware task management application for learning graph structures through a realistic product idea.

Instead of treating tasks as a flat list, TaskGraph models task dependencies as a directed graph and uses that graph to understand blockers, impact, and task importance.

```txt
Task = Node
Dependency = Relationship
```

Core relationship:

```txt
(:Task)-[:DEPENDS_ON]->(:Task)
```

Example:

```txt
API Implementation -[:DEPENDS_ON]-> DB Design
```

Meaning:

```txt
API Implementation cannot progress until DB Design is done.
```

The product idea is:

```txt
Graph structure should help decide what matters most.
```

TaskGraph can calculate graph-derived importance from dependency structure, such as how many downstream tasks are affected by a task.

## Learning Goals

This project is designed to learn:

1. Graph data modeling
2. Neo4j nodes and relationships
3. Cypher queries
4. Directed dependency traversal
5. Cycle detection
6. Available task calculation
7. Impact analysis
8. Graph-based task importance
9. Spring Boot API design
10. Backend layering with Controller, Service, and Repository

## Key Mental Model

Use this rule when reading the graph:

```txt
Follow DEPENDS_ON arrows to find prerequisites.
Follow reverse DEPENDS_ON arrows to find impacted tasks.
```

The arrow points to the prerequisite task.

```txt
A -[:DEPENDS_ON]-> B
```

means:

```txt
A depends on B.
```

## MVP Features

The first version should support:

1. Create tasks
2. List tasks
3. Get a task by id
4. Update task status
5. Add dependencies between tasks
6. Delete dependencies
7. Reject self-dependency
8. Reject cyclic dependency
9. Show available tasks
10. Show blocked reasons
11. Show impact range

## Tech Stack

Backend:

```txt
Java
Spring Boot
Spring Data Neo4j
Maven
JUnit
```

Database:

```txt
Neo4j
Cypher
Docker Compose
```

Frontend, later phase:

```txt
Nuxt
Vue
TypeScript
Tailwind CSS
```

## Project Structure

```txt
taskgraph/
  README.md
  docs/
    api-and-data-model.md
    graph-data-model-plan.md
    implementation-plan.md
  cypher/
  backend/
  frontend/
```

Current focus:

```txt
docs -> cypher -> backend -> frontend
```

## Design Documents

Read these in order:

1. [Graph Data Model Plan](docs/graph-data-model-plan.md)
2. [API and Data Model Design](docs/api-and-data-model.md)
3. [Implementation Plan](docs/implementation-plan.md)
4. [Production-Like Data Model Plan](docs/production-like-data-model.md)
5. [Production-Like API Design](docs/production-like-api-design.md)
6. [Production Implementation Roadmap](docs/production-implementation-roadmap.md)
7. [Authorization Design](docs/authorization-design.md)
8. [Hybrid Consistency Design](docs/hybrid-consistency-design.md)
9. [ID and Naming Conventions](docs/id-and-naming-conventions.md)
10. [Test Strategy](docs/test-strategy.md)
11. [Schema and Migration Design](docs/schema-and-migration-design.md)
12. [Storage Overview and Delete Policy](docs/storage-overview-and-delete-policy.md)
13. [Product Overview](docs/product-overview.md)

## Core API

Base path:

```txt
/api/tasks
```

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

## Core Graph Questions

TaskGraph should answer these questions:

1. What does this task depend on?
2. Why is this task blocked?
3. What tasks are available now?
4. What tasks are affected by this task?
5. Would adding this dependency create a cycle?

## Example Graph

```mermaid
flowchart RL
  release["Release"]
  testing["Testing"]
  frontend["Frontend Implementation"]
  api["API Implementation"]
  db["DB Design"]

  release -->|DEPENDS_ON| testing
  testing -->|DEPENDS_ON| api
  testing -->|DEPENDS_ON| frontend
  frontend -->|DEPENDS_ON| api
  api -->|DEPENDS_ON| db
```

## First Hands-On Target

Before building the backend, use Neo4j Browser to run Cypher manually.

The first hands-on should prove:

1. Tasks can be created as nodes
2. Dependencies can be created as relationships
3. Available tasks can be calculated
4. Blocked reasons can be found
5. Impact range can be traversed
6. Cycles can be detected before insertion

## Run Neo4j

Start Neo4j:

```bash
docker compose up -d
```

Open Neo4j Browser:

```txt
http://localhost:7474
```

Login:

```txt
Username: neo4j
Password: password
```

Bolt connection:

```txt
bolt://localhost:7687
```

Stop Neo4j:

```bash
docker compose down
```

Reset Neo4j data:

```bash
docker compose down -v
```

## Cypher Hands-On

Run these files in order from Neo4j Browser:

```txt
cypher/01_constraints.cypher
cypher/02_seed_tasks.cypher
cypher/03_create_dependencies.cypher
cypher/04_available_tasks.cypher
cypher/05_blocked_reasons.cypher
cypher/06_impact_range.cypher
cypher/07_cycle_detection.cypher
```

Use this when you want to delete the sample graph and retry:

```txt
cypher/99_cleanup.cypher
```

## Run Backend

Start Neo4j first:

```bash
docker compose up -d
```

Run the Spring Boot backend:

```bash
cd backend
mvn spring-boot:run
```

Backend URL:

```txt
http://localhost:8080
```

Create a task:

```bash
curl -X POST http://localhost:8080/api/tasks \
  -H 'Content-Type: application/json' \
  -d '{"title":"DB Design","description":"Design the Neo4j task graph"}'
```

Get tasks:

```bash
curl http://localhost:8080/api/tasks
```

## Environment

The local machine currently has:

```txt
Java 24/25 available
Maven 3.9.11
Docker Compose v2.35.1
```

The project can use a modern Spring Boot version. If compatibility issues appear, use the latest LTS Java supported by the selected Spring Boot version.
# Task-WebApp-Practice
