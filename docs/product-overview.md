# TaskGraph Product Overview

## 1. Concept

TaskGraph is a task management application that uses graph structure to understand task dependencies, impact, and importance.

It can be built without a graph database, but using a graph makes the core value clearer:

```txt
Task dependencies are not just links.
They are signals for importance, urgency, and project risk.
```

The application helps users answer:

1. Which tasks can I work on now?
2. Which tasks are blocked?
3. Why is this task blocked?
4. If this task is delayed, what else is affected?
5. Which tasks are structurally important in the project?

## 2. Product Positioning

Most task tools treat tasks mainly as:

```txt
lists
boards
statuses
assignees
deadlines
```

TaskGraph treats tasks as:

```txt
a dependency graph
```

This makes the app stronger at:

1. Dependency visibility
2. Blocker detection
3. Impact analysis
4. Critical task discovery
5. Graph-based importance scoring

## 3. Core Differentiator

The main differentiator is:

```txt
TaskGraph calculates task importance from the dependency graph.
```

There are two kinds of priority:

```txt
Manual priority
Graph-derived importance
```

Manual priority:

```txt
Set by a human.
Example: LOW, MEDIUM, HIGH, URGENT
```

Graph-derived importance:

```txt
Calculated from dependency structure.
Example: how many tasks are affected if this task is delayed.
```

This means a task can be manually marked as `MEDIUM`, but still be structurally important because many other tasks depend on it.

## 4. Example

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

In a normal task list, `DB Design` may look like just one task.

In TaskGraph, `DB Design` is important because it affects:

```txt
API Implementation
Frontend Implementation
Testing
Release
```

So its graph-derived importance is high.

## 5. Graph-Based Metrics

TaskGraph can calculate metrics such as:

| Metric | Meaning |
| --- | --- |
| `impactCount` | Number of tasks directly or indirectly affected by this task |
| `blockedByCount` | Number of unfinished dependencies blocking this task |
| `directDependentCount` | Number of tasks directly depending on this task |
| `dependencyDepth` | Length of dependency chain |
| `criticalPathScore` | How strongly this task affects long project paths |
| `graphImportance` | Combined graph-based importance score |

Initial MVP metric:

```txt
graphImportance = impactCount
```

Later:

```txt
graphImportance = impactCount + directDependentCount + criticalPathScore
```

## 6. Product Value

TaskGraph is useful when:

1. A project has many dependent tasks
2. Blocking tasks are hard to see in a flat list
3. Teams need to know what to work on first
4. Managers need to understand project risk
5. Developers need to see impact before changing plans

The key value is not just task tracking.

The key value is:

```txt
Dependency-aware decision making.
```

## 7. Why Graph

This system can be built with only an RDB.

For example, task dependencies can be stored in a join table:

```txt
task_dependencies(task_id, dependency_id)
```

But graph queries become more expressive in Neo4j:

```cypher
MATCH (affected:TaskRef)-[:DEPENDS_ON*]->(task:TaskRef)
RETURN task.id, count(DISTINCT affected) AS impactCount
```

Graph is useful because the app frequently asks:

1. What is downstream from this task?
2. What is upstream from this task?
3. Would this edge create a cycle?
4. What is the impact range?
5. Which tasks are structurally important?

## 8. Recommended Production Architecture

Use a hybrid architecture:

```txt
MySQL: source of truth
Neo4j: dependency graph read model
Redis: temporary state and fast counters
```

MySQL owns:

```txt
users
projects
project_members
tasks
comments
roles
audit_logs
```

Neo4j owns:

```txt
TaskRef
DEPENDS_ON
```

Redis owns:

```txt
sessions
refresh token state
rate limits
notification counters
```

This keeps the app production-friendly while preserving the graph advantage.

## 9. Product Scope

### MVP

1. Create tasks
2. Add dependencies
3. Reject cycles
4. Show available tasks
5. Show blocked reasons
6. Show impact range
7. Show graph importance score

### Production-Like Version

1. Users and authentication
2. Projects
3. Project members and roles
4. Project-scoped tasks
5. Comments
6. Graph-based importance ranking
7. Redis-backed sessions and rate limits

## 10. One-Sentence Description

English:

```txt
TaskGraph is a dependency-aware task management application that uses graph analysis to identify available, blocked, high-impact, and structurally important tasks.
```

Japanese:

```txt
TaskGraphは、タスク依存関係をGraphとして分析し、実行可能タスク、ブロック理由、影響範囲、構造的に重要なタスクを可視化するタスク管理アプリです。
```

