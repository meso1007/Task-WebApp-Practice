# Test Strategy

## 1. Purpose

This document defines how TaskGraph should be tested as it grows from MVP to production-like architecture.

## 2. Test Layers

| Layer | Purpose | Tool |
| --- | --- | --- |
| Unit test | Business rules | JUnit, Mockito |
| Repository integration test | Cypher / SQL correctness | Spring Boot Test |
| API integration test | Controller + Service + DB | Spring Boot Test |
| Manual API test | Learning and exploration | Postman |
| End-to-end test | Full app behavior | Later |

## 3. Current Test Coverage

Current:

```txt
TaskServiceTest
```

Covers:

1. Task creation
2. Status update
3. Missing task error
4. Dependency creation
5. Missing task dependency error
6. Self-dependency rejection
7. Cycle rejection
8. Available tasks mapping
9. Blocked reasons mapping
10. Impact range mapping

## 4. Unit Test Rules

Use unit tests for:

1. Service decisions
2. Permission checks
3. Error cases
4. DTO mapping when useful

Mock:

```txt
Repository
AuthorizationService
Clock if time becomes important
```

Do not use real Neo4j in unit tests.

## 5. Repository Integration Tests

Use repository integration tests for:

1. Cypher correctness
2. Neo4j relationship creation
3. Cycle detection
4. Available task calculation
5. Impact range traversal
6. Graph importance calculation

Recommended test cases:

1. Upsert `TaskRef`
2. Add `TaskRef -[:DEPENDS_ON]-> TaskRef`
3. Reject cross-project dependency at Service level
4. `wouldCreateCycle` returns true for invalid edge
5. `findAvailableTasks` returns only unblocked tasks

## 6. API Integration Tests

Use API integration tests for:

1. Request validation
2. HTTP status codes
3. Error response format
4. Auth and permission behavior
5. End-to-end API flow

Example flow:

```txt
create project
create DB task
create API task
add API -> DB dependency
mark DB as DONE
assert API is available
```

## 7. Permission Tests

Required when roles are introduced:

1. Viewer cannot create task
2. Member can create task
3. Member cannot add project member
4. Maintainer can add project member
5. Owner can change roles
6. Last owner cannot be removed
7. Non-member cannot view project

## 8. Hybrid DB Tests

When MySQL and Redis are introduced:

1. Signup creates MySQL user
2. Signup creates Neo4j UserRef or marks sync pending
3. Login creates Redis refresh/session state
4. Logout removes Redis token state
5. Comment creation checks Neo4j access and writes MySQL comment

## 9. Test Data Strategy

Use named fixture builders:

```txt
TestUsers.owner()
TestProjects.taskGraph()
TestTasks.dbDesign()
TestTasks.apiImplementation()
```

Avoid unclear test data like:

```txt
foo
bar
test1
```

Use names that explain the graph.

## 10. Manual Postman Strategy

Maintain a Postman collection with folders:

```txt
Auth
Projects
Members
Tasks
Dependencies
Comments
```

For learning, keep manual checks even after automated tests exist.

Manual checks help visualize:

1. Graph direction
2. Available task changes
3. Blocked reasons
4. Cycle rejection
