# ID and Naming Conventions

## 1. Purpose

This document defines naming and ID rules for TaskGraph.

Consistent IDs matter because the system may reference records across:

```txt
Neo4j
MySQL
Redis
API URLs
```

## 2. Public ID Format

Use prefixed IDs:

```txt
user_xxx
project_xxx
task_xxx
comment_xxx
role_xxx
audit_xxx
```

Examples:

```txt
user_01hv...
project_01hv...
task_01hv...
comment_01hv...
```

## 3. UUID vs ULID

Recommended:

```txt
ULID for public IDs
```

Why:

1. Sortable by time
2. URL-friendly
3. Easier to scan than UUID

Acceptable for MVP:

```txt
UUID with prefix
```

Current project uses:

```txt
task_ + UUID
```

Future improvement:

```txt
task_ + ULID
```

## 4. Database Internal IDs

Neo4j has internal node IDs and element IDs.

Do not expose them through the API.

Always use application-level IDs:

```txt
Task.id
Project.id
User.id
```

## 5. Naming Rules

Java packages:

```txt
controller
service
repository
domain
dto
exception
```

Class names:

```txt
ProjectController
ProjectService
ProjectRepository
Project
CreateProjectRequest
ProjectResponse
ProjectNotFoundException
```

API paths:

```txt
lowercase
plural resources
hyphenated sub-resources
```

Examples:

```txt
/api/projects
/api/projects/{projectId}/members
/api/tasks/{taskId}/blocked-reasons
```

## 6. Neo4j Labels and Relationships

Labels:

```txt
Task
Project
UserRef
```

Relationship types:

```txt
HAS_TASK
DEPENDS_ON
MEMBER_OF
ASSIGNED_TO
CREATED
```

Relationship type rules:

```txt
UPPER_SNAKE_CASE
verb or relationship phrase
direction must be documented
```

## 7. MySQL Tables

Use snake_case plural table names:

```txt
users
roles
user_roles
projects
project_members
tasks
comments
audit_logs
outbox_events
```

Columns:

```txt
id
created_at
updated_at
deleted_at
```

## 8. Redis Keys

Use colon-separated keys:

```txt
session:{sessionId}
refresh:{tokenId}
rate-limit:login:{ip}
notification-count:{userId}
```

Every Redis key must define:

1. Owner feature
2. Value format
3. TTL
4. Whether it can be rebuilt

## 9. Error Codes

Use upper snake case:

```txt
TASK_NOT_FOUND
PROJECT_NOT_FOUND
CYCLIC_DEPENDENCY
CROSS_PROJECT_DEPENDENCY
FORBIDDEN
```

## 10. Timestamp Rules

API timestamps:

```txt
ISO-8601
```

Java type:

```txt
ZonedDateTime
```

Neo4j:

```txt
datetime()
```

MySQL:

```txt
datetime(6)
```

Use UTC consistently at the application boundary. Avoid mixing timezone-aware and timezone-less values without a clear conversion rule.
