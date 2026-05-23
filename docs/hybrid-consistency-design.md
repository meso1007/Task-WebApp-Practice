# Hybrid Consistency Design

## 1. Purpose

TaskGraph may use multiple databases:

```txt
Neo4j
MySQL
Redis
```

This document defines how to avoid inconsistent data when one operation touches more than one store.

## 2. Main Problem

In a single database transaction, commit and rollback are simple.

In a hybrid system, this can happen:

```txt
MySQL write succeeds
Neo4j write fails
```

or:

```txt
Neo4j write succeeds
MySQL audit log fails
```

The design must define which store is the source of truth for each use case.

## 3. Source of Truth Rules

| Use case | Source of truth |
| --- | --- |
| User account | MySQL |
| Password hash | MySQL |
| Global role | MySQL |
| Project | MySQL |
| Project membership | MySQL |
| Task | MySQL |
| Task dependency | Neo4j |
| Comment | MySQL |
| Audit log | MySQL |
| Session | Redis |
| Rate limit | Redis |

## 4. Write Strategy

### User Signup

Source of truth:

```txt
MySQL
```

Steps:

1. Insert user into MySQL.
2. Redis/session work happens later during login.
3. No Neo4j write is required for signup.

Reason:

```txt
Login must not depend on Neo4j.
```

### Create Project

Source of truth:

```txt
MySQL
```

Steps:

1. Validate current user exists in MySQL.
2. Create project in MySQL.
3. Create OWNER project_members row in MySQL.
4. Write audit log to MySQL.

If audit log fails:

```txt
Do not roll back project in early versions.
Log error and retry later.
```

### Create Task

Source of truth:

```txt
MySQL
```

Steps:

1. Check project membership in MySQL.
2. Validate assignee membership in MySQL.
3. Create Task in MySQL.
4. Upsert TaskRef in Neo4j for dependency analysis.
5. Write audit log in MySQL.

### Create Comment

Source of truth:

```txt
MySQL
```

Steps:

1. Check task exists and user can access task's project in MySQL.
2. Insert comment into MySQL.
3. Increment Redis notification counter if needed.

If Redis fails:

```txt
Do not fail comment creation.
```

## 5. Sync Status Fields

For MySQL tasks that need Neo4j TaskRef sync:

```txt
graph_sync_status
graph_synced_at
```

Values:

```txt
SYNCED
PENDING
FAILED
```

Use this only for records that need a Neo4j representation.

## 6. Idempotency

Cross-store retry operations must be idempotent.

Use `MERGE` in Neo4j:

```cypher
MERGE (user:UserRef {id: $userId})
SET user.displayName = $displayName
```

Use unique constraints in MySQL:

```txt
users.email unique
```

Use deterministic IDs:

```txt
user_...
project_...
task_...
comment_...
```

## 7. Outbox Pattern Later

For a serious production version, use an outbox table.

Example:

```txt
outbox_events
  id
  event_type
  payload
  status
  created_at
  processed_at
```

Use cases:

1. Create UserRef after user signup
2. Write audit log after graph mutation
3. Send notifications after comments

Do not implement outbox in the first production-like phase unless needed.

## 8. Redis Consistency Rule

Redis is not the source of truth for durable business data.

Allowed:

```txt
session
refresh token state
rate limit count
notification unread count cache
short-lived task list cache
```

Not allowed:

```txt
only copy of a task
only copy of a comment
only copy of a project membership
```

## 9. Failure Handling Matrix

| Operation | Failure | Behavior |
| --- | --- | --- |
| Signup | MySQL fails | Return error |
| Signup | Neo4j UserRef fails | Mark sync pending |
| Login | Redis unavailable | Prefer fail closed for refresh-token storage |
| Create project | Neo4j fails | Return error |
| Create project | Audit log fails | Keep project, retry audit |
| Create task | Neo4j fails | Return error |
| Create comment | MySQL fails | Return error |
| Create comment | Redis counter fails | Keep comment |

## 10. Required Tests

1. UserRef creation is idempotent
2. Project creation creates OWNER membership
3. Missing UserRef can be recreated
4. Redis failure does not break comment creation
5. Cross-project dependency is rejected
6. Comment creation fails when task access check fails
