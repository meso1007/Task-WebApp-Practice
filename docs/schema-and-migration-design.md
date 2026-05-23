# Schema and Migration Design

## 1. Purpose

TaskGraph will eventually use:

```txt
Neo4j
MySQL
Redis
```

This document defines how schema, constraints, migrations, and seed data should be managed.

## 2. Neo4j Schema

Neo4j schema means:

1. Constraints
2. Indexes
3. Seed scripts

Required constraints:

```cypher
CREATE CONSTRAINT task_id_unique IF NOT EXISTS
FOR (task:Task)
REQUIRE task.id IS UNIQUE;

CREATE CONSTRAINT project_id_unique IF NOT EXISTS
FOR (project:Project)
REQUIRE project.id IS UNIQUE;

CREATE CONSTRAINT user_ref_id_unique IF NOT EXISTS
FOR (user:UserRef)
REQUIRE user.id IS UNIQUE;
```

Optional indexes:

```cypher
CREATE INDEX task_status_index IF NOT EXISTS
FOR (task:Task)
ON (task.status);

CREATE INDEX project_status_index IF NOT EXISTS
FOR (project:Project)
ON (project.status);
```

## 3. Neo4j Migration Strategy

For the learning project, keep versioned Cypher files:

```txt
cypher/migrations/
  V001__task_constraints.cypher
  V002__project_constraints.cypher
  V003__user_ref_constraints.cypher
```

For production, consider:

1. Liquibase Neo4j extension
2. Custom migration runner
3. Startup migration component with strict tracking

Do not rely on manual Neo4j Browser execution in production.

## 4. MySQL Migration Strategy

Use Flyway.

Directory:

```txt
backend/src/main/resources/db/migration/
```

Files:

```txt
V001__create_users.sql
V002__create_roles.sql
V003__create_projects.sql
V004__create_project_members.sql
V005__create_tasks.sql
V006__create_comments.sql
V007__create_audit_logs.sql
V008__create_outbox_events.sql
```

Rules:

1. Never edit an applied migration.
2. Add a new migration for changes.
3. Use `datetime(6)` for timestamps.
4. Use unique indexes for natural uniqueness like email.
5. Store application timestamps in UTC.

## 5. Redis Schema Strategy

Redis has no schema, so key naming is the schema.

Document every key:

| Key | Value | TTL | Owner |
| --- | --- | --- | --- |
| `session:{sessionId}` | `userId` | 7 days | Auth |
| `refresh:{tokenId}` | `userId` | 30 days | Auth |
| `rate-limit:login:{ip}` | count | 1 minute | Auth |
| `notification-count:{userId}` | integer | none or rebuildable | Notification |

Redis rule:

```txt
Every temporary key should have a TTL unless there is a clear reason.
```

## 6. Seed Data

Local seed data should include:

1. One owner user
2. One maintainer user
3. One member user
4. One viewer user
5. One project
6. Five tasks
7. A realistic dependency graph

Example graph:

```txt
Release -> Testing
Testing -> API Implementation
Testing -> Frontend Implementation
Frontend Implementation -> API Implementation
API Implementation -> DB Design
```

## 7. Cleanup Strategy

Local cleanup:

```cypher
MATCH (node)
DETACH DELETE node;
```

MySQL cleanup:

```sql
TRUNCATE comments, user_roles, roles, users, audit_logs RESTART IDENTITY CASCADE;
```

Redis cleanup:

```txt
FLUSHDB
```

Only use cleanup commands in local or test environments.

## 8. Environment Separation

Use profiles:

```txt
local
test
prod
```

Local:

```txt
Docker Compose databases
simple credentials
seed data allowed
```

Test:

```txt
isolated test databases
repeatable cleanup
no dependency on developer's local data
```

Production:

```txt
no seed data
strict migrations
managed secrets
backups
```
