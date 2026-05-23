# Production-Like API Design

## 1. Purpose

This document defines API design for the production-like TaskGraph model.

It expands the MVP API into a realistic task management API with:

1. Authentication
2. Users
3. Projects
4. Project members
5. Project roles
6. Tasks
7. Task dependencies
8. Comments

## 2. Base Rules

Base URL:

```txt
/api
```

Response format:

```json
{
  "id": "resource_id",
  "createdAt": "2026-05-23T10:00:00Z",
  "updatedAt": "2026-05-23T10:00:00Z"
}
```

Error format:

```json
{
  "code": "PROJECT_NOT_FOUND",
  "message": "Project not found"
}
```

Authentication:

```txt
Authorization: Bearer {accessToken}
```

## 3. Resource Overview

```txt
User
Project
ProjectMember
Task
TaskDependency
Comment
```

Recommended URL shape:

```txt
/api/projects/{projectId}/tasks
```

Use nested URLs when the resource clearly belongs to a parent.

Use direct URLs when the resource has its own identity.

Example:

```txt
GET /api/tasks/{taskId}
PATCH /api/comments/{commentId}
```

## 4. Auth APIs

### 4.1 Signup

```http
POST /api/auth/signup
```

Request:

```json
{
  "email": "user@example.com",
  "password": "password123",
  "displayName": "Shoya"
}
```

Response `201 Created`:

```json
{
  "user": {
    "id": "user_01",
    "email": "user@example.com",
    "displayName": "Shoya"
  },
  "accessToken": "jwt_access_token",
  "refreshToken": "refresh_token"
}
```

### 4.2 Login

```http
POST /api/auth/login
```

Request:

```json
{
  "email": "user@example.com",
  "password": "password123"
}
```

Response `200 OK`:

```json
{
  "user": {
    "id": "user_01",
    "email": "user@example.com",
    "displayName": "Shoya"
  },
  "accessToken": "jwt_access_token",
  "refreshToken": "refresh_token"
}
```

### 4.3 Refresh Token

```http
POST /api/auth/refresh
```

Request:

```json
{
  "refreshToken": "refresh_token"
}
```

Response `200 OK`:

```json
{
  "accessToken": "new_jwt_access_token",
  "refreshToken": "new_refresh_token"
}
```

### 4.4 Logout

```http
POST /api/auth/logout
```

Request:

```json
{
  "refreshToken": "refresh_token"
}
```

Response:

```txt
204 No Content
```

### 4.5 Me

```http
GET /api/auth/me
```

Response `200 OK`:

```json
{
  "id": "user_01",
  "email": "user@example.com",
  "displayName": "Shoya",
  "globalRoles": ["USER"]
}
```

## 5. User APIs

### 5.1 Get User

```http
GET /api/users/{userId}
```

Response:

```json
{
  "id": "user_01",
  "email": "user@example.com",
  "displayName": "Shoya"
}
```

### 5.2 Update Current User

```http
PATCH /api/users/me
```

Request:

```json
{
  "displayName": "Shoya Horiuchi"
}
```

Response:

```json
{
  "id": "user_01",
  "email": "user@example.com",
  "displayName": "Shoya Horiuchi"
}
```

## 6. Project APIs

### 6.1 Create Project

```http
POST /api/projects
```

Request:

```json
{
  "name": "TaskGraph MVP",
  "description": "Build a graph-based task management app"
}
```

Response `201 Created`:

```json
{
  "id": "project_01",
  "name": "TaskGraph MVP",
  "description": "Build a graph-based task management app",
  "status": "ACTIVE",
  "createdAt": "2026-05-23T10:00:00Z",
  "updatedAt": "2026-05-23T10:00:00Z"
}
```

Side effects:

```txt
Current user becomes OWNER of the project.
```

Graph:

```txt
(:UserRef)-[:MEMBER_OF {role: "OWNER"}]->(:Project)
```

### 6.2 List Projects

```http
GET /api/projects
```

Returns projects where the current user is a member.

Response:

```json
[
  {
    "id": "project_01",
    "name": "TaskGraph MVP",
    "description": "Build a graph-based task management app",
    "status": "ACTIVE",
    "role": "OWNER",
    "createdAt": "2026-05-23T10:00:00Z",
    "updatedAt": "2026-05-23T10:00:00Z"
  }
]
```

### 6.3 Get Project

```http
GET /api/projects/{projectId}
```

Response:

```json
{
  "id": "project_01",
  "name": "TaskGraph MVP",
  "description": "Build a graph-based task management app",
  "status": "ACTIVE",
  "createdAt": "2026-05-23T10:00:00Z",
  "updatedAt": "2026-05-23T10:00:00Z"
}
```

### 6.4 Update Project

```http
PATCH /api/projects/{projectId}
```

Request:

```json
{
  "name": "TaskGraph Production MVP",
  "description": "Build a production-like task graph app",
  "status": "ACTIVE"
}
```

Response:

```json
{
  "id": "project_01",
  "name": "TaskGraph Production MVP",
  "description": "Build a production-like task graph app",
  "status": "ACTIVE",
  "createdAt": "2026-05-23T10:00:00Z",
  "updatedAt": "2026-05-23T11:00:00Z"
}
```

### 6.5 Delete Project

```http
DELETE /api/projects/{projectId}
```

Response:

```txt
204 No Content
```

Recommended first version:

```txt
Soft delete by setting status = DELETED and deletedAt = now.
```

## 7. Project Member APIs

### 7.1 List Members

```http
GET /api/projects/{projectId}/members
```

Response:

```json
[
  {
    "userId": "user_01",
    "displayName": "Shoya",
    "role": "OWNER",
    "joinedAt": "2026-05-23T10:00:00Z"
  }
]
```

### 7.2 Add Member

```http
POST /api/projects/{projectId}/members
```

Request:

```json
{
  "userId": "user_02",
  "role": "MEMBER"
}
```

Response:

```txt
204 No Content
```

Graph:

```txt
(:UserRef {id: "user_02"})-[:MEMBER_OF {role: "MEMBER"}]->(:Project {id: "project_01"})
```

### 7.3 Update Member Role

```http
PATCH /api/projects/{projectId}/members/{userId}/role
```

Request:

```json
{
  "role": "MAINTAINER"
}
```

Response:

```txt
204 No Content
```

### 7.4 Remove Member

```http
DELETE /api/projects/{projectId}/members/{userId}
```

Response:

```txt
204 No Content
```

Rule:

```txt
Cannot remove the last OWNER from a project.
```

## 8. Task APIs

### 8.1 Create Task In Project

```http
POST /api/projects/{projectId}/tasks
```

Request:

```json
{
  "title": "API Implementation",
  "description": "Implement task APIs with Spring Boot",
  "priority": "MEDIUM",
  "assigneeUserId": "user_01",
  "dueDate": "2026-06-01"
}
```

Response `201 Created`:

```json
{
  "id": "task_01",
  "projectId": "project_01",
  "title": "API Implementation",
  "description": "Implement task APIs with Spring Boot",
  "status": "TODO",
  "priority": "MEDIUM",
  "assigneeUserId": "user_01",
  "createdByUserId": "user_01",
  "dueDate": "2026-06-01",
  "createdAt": "2026-05-23T10:00:00Z",
  "updatedAt": "2026-05-23T10:00:00Z"
}
```

Graph:

```txt
(:Project)-[:HAS_TASK]->(:Task)
(:UserRef)-[:CREATED]->(:Task)
(:UserRef)-[:ASSIGNED_TO]->(:Task)
```

### 8.2 List Project Tasks

```http
GET /api/projects/{projectId}/tasks
```

Optional query params:

```txt
status
assigneeUserId
priority
```

Example:

```http
GET /api/projects/project_01/tasks?status=TODO&assigneeUserId=user_01
```

Response:

```json
[
  {
    "id": "task_01",
    "projectId": "project_01",
    "title": "API Implementation",
    "status": "TODO",
    "priority": "MEDIUM",
    "assigneeUserId": "user_01"
  }
]
```

### 8.3 Get Task

```http
GET /api/tasks/{taskId}
```

Response:

```json
{
  "id": "task_01",
  "projectId": "project_01",
  "title": "API Implementation",
  "description": "Implement task APIs with Spring Boot",
  "status": "TODO",
  "priority": "MEDIUM",
  "assigneeUserId": "user_01",
  "createdByUserId": "user_01",
  "dueDate": "2026-06-01",
  "createdAt": "2026-05-23T10:00:00Z",
  "updatedAt": "2026-05-23T10:00:00Z"
}
```

### 8.4 Update Task

```http
PATCH /api/tasks/{taskId}
```

Request:

```json
{
  "title": "API Implementation",
  "description": "Implement all task APIs",
  "priority": "HIGH",
  "assigneeUserId": "user_02",
  "dueDate": "2026-06-03"
}
```

Response:

```json
{
  "id": "task_01",
  "projectId": "project_01",
  "title": "API Implementation",
  "description": "Implement all task APIs",
  "status": "TODO",
  "priority": "HIGH",
  "assigneeUserId": "user_02",
  "createdByUserId": "user_01",
  "dueDate": "2026-06-03",
  "createdAt": "2026-05-23T10:00:00Z",
  "updatedAt": "2026-05-23T11:00:00Z"
}
```

### 8.5 Update Task Status

```http
PATCH /api/tasks/{taskId}/status
```

Request:

```json
{
  "status": "DONE"
}
```

Response:

```json
{
  "id": "task_01",
  "status": "DONE",
  "updatedAt": "2026-05-23T11:00:00Z"
}
```

### 8.6 Delete Task

```http
DELETE /api/tasks/{taskId}
```

Response:

```txt
204 No Content
```

Recommended first version:

```txt
Soft delete by setting status = DELETED and deletedAt = now.
```

## 9. Task Dependency APIs

### 9.1 Add Dependency

```http
POST /api/tasks/{taskId}/dependencies/{dependencyId}
```

Meaning:

```txt
Task {taskId} depends on Task {dependencyId}.
```

Response:

```txt
204 No Content
```

Rules:

1. Both tasks must exist
2. Both tasks must belong to the same project
3. Current user must have write access to the project
4. Self-dependency is rejected
5. Cyclic dependency is rejected
6. Duplicate dependency is idempotent

### 9.2 Delete Dependency

```http
DELETE /api/tasks/{taskId}/dependencies/{dependencyId}
```

Response:

```txt
204 No Content
```

### 9.3 Get Task Dependencies

```http
GET /api/tasks/{taskId}/dependencies
```

Returns tasks that this task depends on.

Response:

```json
[
  {
    "id": "task_db",
    "title": "DB Design",
    "status": "DONE"
  }
]
```

### 9.4 Get Blocked Reasons

```http
GET /api/tasks/{taskId}/blocked-reasons
```

Response:

```json
[
  {
    "id": "task_api",
    "title": "API Implementation",
    "status": "TODO"
  }
]
```

### 9.5 Get Impact Range

```http
GET /api/tasks/{taskId}/impact
```

Response:

```json
[
  {
    "id": "task_testing",
    "title": "Testing",
    "status": "TODO",
    "distance": 1
  },
  {
    "id": "task_release",
    "title": "Release",
    "status": "TODO",
    "distance": 2
  }
]
```

### 9.6 Get Available Project Tasks

```http
GET /api/projects/{projectId}/tasks/available
```

Response:

```json
[
  {
    "id": "task_db",
    "title": "DB Design",
    "status": "TODO"
  }
]
```

## 10. Comment APIs

### 10.1 Create Comment

```http
POST /api/tasks/{taskId}/comments
```

Request:

```json
{
  "body": "This API should return available tasks by project."
}
```

Response `201 Created`:

```json
{
  "id": "comment_01",
  "taskId": "task_01",
  "authorUserId": "user_01",
  "body": "This API should return available tasks by project.",
  "createdAt": "2026-05-23T10:00:00Z",
  "updatedAt": "2026-05-23T10:00:00Z"
}
```

### 10.2 List Task Comments

```http
GET /api/tasks/{taskId}/comments
```

Query params:

```txt
page
size
```

Response:

```json
{
  "items": [
    {
      "id": "comment_01",
      "taskId": "task_01",
      "authorUserId": "user_01",
      "authorDisplayName": "Shoya",
      "body": "This API should return available tasks by project.",
      "createdAt": "2026-05-23T10:00:00Z",
      "updatedAt": "2026-05-23T10:00:00Z"
    }
  ],
  "page": 0,
  "size": 20,
  "total": 1
}
```

### 10.3 Update Comment

```http
PATCH /api/comments/{commentId}
```

Request:

```json
{
  "body": "This API should return available tasks scoped by project."
}
```

Response:

```json
{
  "id": "comment_01",
  "taskId": "task_01",
  "authorUserId": "user_01",
  "body": "This API should return available tasks scoped by project.",
  "createdAt": "2026-05-23T10:00:00Z",
  "updatedAt": "2026-05-23T11:00:00Z"
}
```

### 10.4 Delete Comment

```http
DELETE /api/comments/{commentId}
```

Response:

```txt
204 No Content
```

Recommended first version:

```txt
Soft delete by setting deletedAt.
```

Delete policy:

```txt
Business resources are soft deleted.
Relationship resources such as dependencies can be physically deleted.
Redis session/token keys are deleted or expired by TTL.
```

## 11. Role and Permission Rules

Project roles:

```txt
OWNER
MAINTAINER
MEMBER
VIEWER
```

Permission matrix:

| Action | OWNER | MAINTAINER | MEMBER | VIEWER |
| --- | --- | --- | --- | --- |
| View project | yes | yes | yes | yes |
| Update project | yes | yes | no | no |
| Delete project | yes | no | no | no |
| Add member | yes | yes | no | no |
| Remove member | yes | yes | no | no |
| Change member role | yes | no | no | no |
| Create task | yes | yes | yes | no |
| Update task | yes | yes | yes | no |
| Delete task | yes | yes | no | no |
| Add dependency | yes | yes | yes | no |
| Comment | yes | yes | yes | no |

## 12. Error Codes

| HTTP Status | Code | Meaning |
| --- | --- | --- |
| 400 | `VALIDATION_ERROR` | Request body or params are invalid |
| 400 | `SELF_DEPENDENCY` | Task cannot depend on itself |
| 400 | `CYCLIC_DEPENDENCY` | Dependency would create a cycle |
| 400 | `CROSS_PROJECT_DEPENDENCY` | Tasks belong to different projects |
| 401 | `UNAUTHENTICATED` | Login is required |
| 403 | `FORBIDDEN` | User does not have permission |
| 404 | `USER_NOT_FOUND` | User not found |
| 404 | `PROJECT_NOT_FOUND` | Project not found |
| 404 | `TASK_NOT_FOUND` | Task not found |
| 404 | `COMMENT_NOT_FOUND` | Comment not found |
| 409 | `EMAIL_ALREADY_EXISTS` | Email is already registered |
| 409 | `LAST_OWNER_REMOVAL` | Cannot remove the last project owner |

## 13. Implementation Order

Recommended order:

1. Project CRUD
2. Project-scoped Task CRUD
3. Project available tasks
4. Same-project dependency validation
5. UserRef and project members
6. Permission checks
7. MySQL users
8. Auth APIs
9. Comments
10. Redis session or refresh token storage

Do not implement auth first unless the learning goal is authentication.

For Graph learning, the next best API set is:

```txt
POST /api/projects
GET  /api/projects
POST /api/projects/{projectId}/tasks
GET  /api/projects/{projectId}/tasks
GET  /api/projects/{projectId}/tasks/available
```
