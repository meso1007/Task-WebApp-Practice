# TaskGraph Graph Data Model Plan

## 1. Purpose

This document defines the graph data model for TaskGraph.

The goal is to understand graph structures by modeling task dependencies directly as nodes and relationships.

Core idea:

```txt
Task = Node
Dependency = Relationship
```

TaskGraph does not treat tasks as a flat list. It treats them as a directed graph.

## 2. Graph Model Summary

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

Important:

```txt
The arrow points to the prerequisite task.
```

So the relationship direction is not the execution order. It is the dependency direction.

## 3. Node Design

### Task Node

Label:

```txt
:Task
```

Properties:

| Property | Type | Required | Example | Description |
| --- | --- | --- | --- | --- |
| id | string | yes | `task_01hxyz` | Application-level unique id |
| title | string | yes | `API Implementation` | Task title |
| description | string | no | `Implement task APIs` | Task description |
| status | string | yes | `TODO` | Task state |
| createdAt | datetime | yes | `2026-05-23T10:00:00Z` | Created timestamp |
| updatedAt | datetime | yes | `2026-05-23T11:00:00Z` | Updated timestamp |

Status values:

```txt
TODO
IN_PROGRESS
DONE
```

Example node:

```cypher
CREATE (:Task {
  id: "api-implementation",
  title: "API Implementation",
  description: "Implement task APIs with Spring Boot",
  status: "TODO",
  createdAt: datetime(),
  updatedAt: datetime()
})
```

## 4. Relationship Design

### DEPENDS_ON

Type:

```txt
:DEPENDS_ON
```

Pattern:

```txt
(:Task)-[:DEPENDS_ON]->(:Task)
```

Meaning:

```txt
left task depends on right task
```

Example:

```cypher
MATCH (api:Task {id: "api-implementation"})
MATCH (db:Task {id: "db-design"})
MERGE (api)-[:DEPENDS_ON]->(db)
```

Relationship properties:

For the MVP, no relationship properties are required.

Possible future properties:

| Property | Type | Description |
| --- | --- | --- |
| createdAt | datetime | When dependency was created |
| reason | string | Why this dependency exists |
| type | string | Dependency type, such as hard or soft |

Do not add them in the MVP unless they are needed.

## 5. Example Graph

Tasks:

```txt
DB Design
API Implementation
Frontend Implementation
Testing
Release
```

Dependencies:

```txt
API Implementation depends on DB Design
Frontend Implementation depends on API Implementation
Testing depends on API Implementation
Testing depends on Frontend Implementation
Release depends on Testing
```

Graph:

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

Reading the graph:

```txt
Release depends on Testing.
Testing depends on API Implementation and Frontend Implementation.
Frontend Implementation depends on API Implementation.
API Implementation depends on DB Design.
```

## 6. Direction Rules

This project uses this direction:

```txt
dependent task -> prerequisite task
```

Example:

```txt
Testing -> API Implementation
```

Meaning:

```txt
Testing depends on API Implementation.
```

Why this direction is useful:

| Query | Traversal |
| --- | --- |
| What does this task depend on? | Follow outgoing `DEPENDS_ON` |
| Why is this task blocked? | Follow outgoing `DEPENDS_ON` and find unfinished nodes |
| What will be affected by this task? | Follow incoming reverse `DEPENDS_ON` |
| Would this dependency create a cycle? | Check whether dependency can already reach task |

## 7. Core Graph Questions

The application should answer these graph questions.

### 7.1 What tasks does this task depend on?

Graph pattern:

```txt
(task)-[:DEPENDS_ON]->(dependency)
```

Cypher:

```cypher
MATCH (:Task {id: $taskId})-[:DEPENDS_ON]->(dependency:Task)
RETURN dependency
```

### 7.2 What tasks are available now?

Definition:

```txt
A task is available when:
1. the task itself is not DONE
2. all direct dependencies are DONE
```

Cypher:

```cypher
MATCH (task:Task)
WHERE task.status <> "DONE"
AND NOT EXISTS {
  MATCH (task)-[:DEPENDS_ON]->(dependency:Task)
  WHERE dependency.status <> "DONE"
}
RETURN task
```

Graph concept:

```txt
Filter nodes by the state of adjacent nodes.
```

### 7.3 Why is this task blocked?

Definition:

```txt
A task is blocked by its unfinished direct dependencies.
```

Cypher:

```cypher
MATCH (:Task {id: $taskId})-[:DEPENDS_ON]->(dependency:Task)
WHERE dependency.status <> "DONE"
RETURN dependency
```

Graph concept:

```txt
Direct outgoing traversal.
```

### 7.4 What tasks are impacted by this task?

Definition:

```txt
Impacted tasks are tasks that directly or indirectly depend on the selected task.
```

Cypher:

```cypher
MATCH (affected:Task)-[:DEPENDS_ON*]->(:Task {id: $taskId})
RETURN DISTINCT affected
```

Graph concept:

```txt
Reverse dependency lookup through variable-length paths.
```

### 7.5 Would adding this dependency create a cycle?

Before adding:

```txt
task -[:DEPENDS_ON]-> dependency
```

Check if this already exists:

```txt
dependency -[:DEPENDS_ON*]-> task
```

Cypher:

```cypher
MATCH (task:Task {id: $taskId})
MATCH (dependency:Task {id: $dependencyId})
RETURN EXISTS {
  MATCH (dependency)-[:DEPENDS_ON*]->(task)
} AS wouldCreateCycle
```

Graph concept:

```txt
Cycle detection by path existence.
```

## 8. Valid Graph Rules

### Rule 1: A task can have zero dependencies

```txt
DB Design
```

This task is available if its status is not `DONE`.

### Rule 2: A task can have one dependency

```txt
API Implementation -> DB Design
```

`API Implementation` is available only when `DB Design` is `DONE`.

### Rule 3: A task can have many dependencies

```txt
Testing -> API Implementation
Testing -> Frontend Implementation
```

`Testing` is available only when both dependencies are `DONE`.

### Rule 4: Many tasks can depend on the same task

```txt
Frontend Implementation -> API Implementation
Testing -> API Implementation
```

If `API Implementation` changes, multiple tasks may be impacted.

### Rule 5: Cycles are invalid

Invalid:

```txt
A -> B
B -> C
C -> A
```

This creates a dependency loop.

In a task dependency graph, cycles make execution order impossible.

## 9. Invalid Graph Patterns

### Self Dependency

Invalid:

```txt
A -> A
```

Reason:

```txt
A task cannot wait for itself.
```

### Cyclic Dependency

Invalid:

```txt
A -> B -> C -> A
```

Reason:

```txt
No task in the cycle can be completed first.
```

### Duplicate Dependency

Duplicate relationships should not be created.

Use:

```cypher
MERGE (task)-[:DEPENDS_ON]->(dependency)
```

instead of:

```cypher
CREATE (task)-[:DEPENDS_ON]->(dependency)
```

## 10. Index and Constraint Plan

Create a unique constraint for `Task.id`.

```cypher
CREATE CONSTRAINT task_id_unique IF NOT EXISTS
FOR (task:Task)
REQUIRE task.id IS UNIQUE
```

Why:

1. Prevent duplicate task ids
2. Speed up lookup by id
3. Make API behavior predictable

Optional indexes for later:

```cypher
CREATE INDEX task_status_index IF NOT EXISTS
FOR (task:Task)
ON (task.status)
```

The status index is optional for the MVP because the dataset is expected to be small.

## 11. Graph Learning Plan

### Step 1: Create nodes

Learn:

```txt
What is a node?
What is a label?
What are properties?
```

Cypher:

```cypher
CREATE (:Task {id: "db-design", title: "DB Design", status: "TODO"})
```

### Step 2: Create relationships

Learn:

```txt
What is a relationship?
What does direction mean?
```

Cypher:

```cypher
MATCH (api:Task {id: "api-implementation"})
MATCH (db:Task {id: "db-design"})
MERGE (api)-[:DEPENDS_ON]->(db)
```

### Step 3: Traverse direct dependencies

Learn:

```txt
How to move from one node to adjacent nodes.
```

Cypher:

```cypher
MATCH (:Task {id: "api-implementation"})-[:DEPENDS_ON]->(dependency)
RETURN dependency
```

### Step 4: Traverse reverse dependencies

Learn:

```txt
How to find tasks affected by another task.
```

Cypher:

```cypher
MATCH (affected)-[:DEPENDS_ON]->(:Task {id: "api-implementation"})
RETURN affected
```

### Step 5: Traverse variable-length paths

Learn:

```txt
How to find indirect dependencies or indirect impact.
```

Cypher:

```cypher
MATCH (affected)-[:DEPENDS_ON*]->(:Task {id: "db-design"})
RETURN DISTINCT affected
```

### Step 6: Detect cycles

Learn:

```txt
How graph paths can prove that a new edge would create a loop.
```

Cypher:

```cypher
MATCH (task:Task {id: "c"})
MATCH (dependency:Task {id: "a"})
RETURN EXISTS {
  MATCH (dependency)-[:DEPENDS_ON*]->(task)
} AS wouldCreateCycle
```

## 12. Implementation Mapping

| Graph concept | Backend location |
| --- | --- |
| Task node | `domain/Task.java` |
| Task status | `domain/TaskStatus.java` |
| DEPENDS_ON relationship | `domain/Task.java` relationship field or repository query |
| Create relationship | `repository/TaskRepository.java` |
| Cycle detection | `repository/TaskRepository.java` and `service/TaskService.java` |
| Business validation | `service/TaskService.java` |
| API exposure | `controller/TaskController.java` |

Recommended rule:

```txt
Keep Cypher in Repository.
Keep business decisions in Service.
```

## 13. MVP Completion Criteria

The graph model is complete when:

1. Tasks are stored as `Task` nodes
2. Dependencies are stored as `DEPENDS_ON` relationships
3. Duplicate relationships are prevented
4. Self-dependency is rejected
5. Cyclic dependency is rejected
6. Available tasks can be calculated from graph relationships
7. Blocked reasons can be returned from unfinished dependencies
8. Impact range can be returned through reverse traversal

## 14. Key Mental Model

Use this phrase when reading the graph:

```txt
Follow DEPENDS_ON arrows to find prerequisites.
Follow reverse DEPENDS_ON arrows to find impacted tasks.
```

