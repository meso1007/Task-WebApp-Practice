// 03_create_dependencies.cypher
// Goal: Create DEPENDS_ON relationships between Task nodes.
//
// Direction rule:
// dependent task -[:DEPENDS_ON]-> prerequisite task

MATCH (api:Task {id: "api-implementation"})
MATCH (db:Task {id: "db-design"})
MERGE (api)-[:DEPENDS_ON]->(db);

MATCH (frontend:Task {id: "frontend-implementation"})
MATCH (api:Task {id: "api-implementation"})
MERGE (frontend)-[:DEPENDS_ON]->(api);

MATCH (testing:Task {id: "testing"})
MATCH (api:Task {id: "api-implementation"})
MERGE (testing)-[:DEPENDS_ON]->(api);

MATCH (testing:Task {id: "testing"})
MATCH (frontend:Task {id: "frontend-implementation"})
MERGE (testing)-[:DEPENDS_ON]->(frontend);

MATCH (release:Task {id: "release"})
MATCH (testing:Task {id: "testing"})
MERGE (release)-[:DEPENDS_ON]->(testing);

// Check direct dependencies.
MATCH (task:Task)-[:DEPENDS_ON]->(dependency:Task)
RETURN task.title AS task, dependency.title AS dependency
ORDER BY task, dependency;

// Visualize the graph.
MATCH path = (:Task)-[:DEPENDS_ON]->(:Task)
RETURN path;

