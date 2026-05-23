// 07_cycle_detection.cypher
// Goal: Check whether adding a dependency would create a cycle.
//
// Before adding:
// task -[:DEPENDS_ON]-> dependency
//
// Check whether:
// dependency -[:DEPENDS_ON*]-> task
//
// already exists.

// Safe example:
// DB Design depends on Release would be invalid because Release already depends on DB Design indirectly.
MATCH (task:Task {id: "db-design"})
MATCH (dependency:Task {id: "release"})
RETURN EXISTS {
  MATCH (dependency)-[:DEPENDS_ON*]->(task)
} AS wouldCreateCycle;

// Another invalid example:
// API Implementation depends on Release would create a cycle.
MATCH (task:Task {id: "api-implementation"})
MATCH (dependency:Task {id: "release"})
RETURN EXISTS {
  MATCH (dependency)-[:DEPENDS_ON*]->(task)
} AS wouldCreateCycle;

// Valid example:
// Release depends on DB Design does not create a cycle, but it is redundant through Testing -> API -> DB.
MATCH (task:Task {id: "release"})
MATCH (dependency:Task {id: "db-design"})
RETURN EXISTS {
  MATCH (dependency)-[:DEPENDS_ON*]->(task)
} AS wouldCreateCycle;

// Self-dependency should be rejected in service logic before cycle detection.
MATCH (task:Task {id: "testing"})
RETURN task.id = task.id AS isSelfDependency;

