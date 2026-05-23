# Authorization Design

## 1. Purpose

This document defines how TaskGraph controls access to projects, tasks, dependencies, and comments.

Authentication answers:

```txt
Who are you?
```

Authorization answers:

```txt
What are you allowed to do?
```

## 2. Role Types

TaskGraph has two role scopes.

### Global Role

Stored in MySQL.

Examples:

```txt
ADMIN
USER
```

Global roles apply across the whole application.

### Project Role

Stored on the Neo4j membership relationship.

```txt
(:UserRef)-[:MEMBER_OF {role}]->(:Project)
```

Project roles:

```txt
OWNER
MAINTAINER
MEMBER
VIEWER
```

Project roles apply only inside one project.

## 3. Permission Matrix

| Action | OWNER | MAINTAINER | MEMBER | VIEWER |
| --- | --- | --- | --- | --- |
| View project | yes | yes | yes | yes |
| Update project | yes | yes | no | no |
| Archive project | yes | no | no | no |
| Delete project | yes | no | no | no |
| View members | yes | yes | yes | yes |
| Add member | yes | yes | no | no |
| Remove member | yes | yes | no | no |
| Change member role | yes | no | no | no |
| Create task | yes | yes | yes | no |
| Update task | yes | yes | yes | no |
| Delete task | yes | yes | no | no |
| Add dependency | yes | yes | yes | no |
| Delete dependency | yes | yes | yes | no |
| View comments | yes | yes | yes | yes |
| Create comment | yes | yes | yes | no |
| Update own comment | yes | yes | yes | no |
| Delete own comment | yes | yes | yes | no |
| Delete any comment | yes | yes | no | no |

## 4. Core Rules

### Rule 1: Project access requires membership

```txt
If a user is not a member of a project, return 404 or 403.
```

Recommended:

```txt
Return 404 for normal users to avoid leaking project existence.
Return 403 for admins or internal tools when useful.
```

### Rule 2: Last OWNER cannot be removed

Invalid:

```txt
Remove the only OWNER from a project.
```

Error:

```txt
409 LAST_OWNER_REMOVAL
```

### Rule 3: Task assignee must be a project member

Invalid:

```txt
Assign task to a user who is not a project member.
```

Error:

```txt
400 ASSIGNEE_NOT_PROJECT_MEMBER
```

### Rule 4: Dependencies must stay inside the same project

Invalid:

```txt
Task in Project A depends on Task in Project B.
```

Error:

```txt
400 CROSS_PROJECT_DEPENDENCY
```

### Rule 5: Comment access follows task project access

If a user can view the task's project, the user can view comments.

If a user can comment in the project, the user can create comments.

## 5. Service-Level Checks

Authorization belongs in the Service layer.

Example:

```txt
TaskService.createTask
  1. Load project role for current user
  2. Check CREATE_TASK permission
  3. Validate assignee is member
  4. Create task in graph
```

Do not put permission decisions directly in Controller.

Do not put permission decisions directly in Repository.

## 6. Suggested Code Shape

```txt
AuthorizationService
  requireProjectPermission(userId, projectId, permission)
  getProjectRole(userId, projectId)
  can(role, permission)
```

Permission enum:

```txt
VIEW_PROJECT
UPDATE_PROJECT
MANAGE_MEMBERS
CREATE_TASK
UPDATE_TASK
DELETE_TASK
MANAGE_DEPENDENCY
CREATE_COMMENT
DELETE_ANY_COMMENT
```

## 7. API Error Mapping

| Case | Status | Code |
| --- | --- | --- |
| Missing token | 401 | `UNAUTHENTICATED` |
| Invalid token | 401 | `UNAUTHENTICATED` |
| Not project member | 404 | `PROJECT_NOT_FOUND` |
| Member lacks permission | 403 | `FORBIDDEN` |
| Last owner removal | 409 | `LAST_OWNER_REMOVAL` |
| Assignee is not member | 400 | `ASSIGNEE_NOT_PROJECT_MEMBER` |
| Cross-project dependency | 400 | `CROSS_PROJECT_DEPENDENCY` |

## 8. Test Cases

Required tests:

1. Viewer cannot create task
2. Member can create task
3. Member cannot add project member
4. Maintainer can add project member
5. Maintainer cannot change owner role
6. Owner can change member role
7. Last owner cannot be removed
8. Non-member cannot access project
9. Task cannot be assigned to non-member
10. Cross-project dependency is rejected

