// 05_blocked_reasons.cypher
// Goal: Find unfinished dependencies that block a task.

// Blocked reasons for Testing.
MATCH (:Task {id: "testing"})-[:DEPENDS_ON]->(dependency:Task)
WHERE dependency.status <> "DONE"
RETURN dependency.id, dependency.title, dependency.status
ORDER BY dependency.id;

// Blocked reasons for Release.
MATCH (:Task {id: "release"})-[:DEPENDS_ON]->(dependency:Task)
WHERE dependency.status <> "DONE"
RETURN dependency.id, dependency.title, dependency.status
ORDER BY dependency.id;

// Full dependency status for Testing.
MATCH (:Task {id: "testing"})-[:DEPENDS_ON]->(dependency:Task)
RETURN dependency.id, dependency.title, dependency.status
ORDER BY dependency.id;

