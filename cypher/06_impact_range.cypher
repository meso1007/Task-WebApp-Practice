// 06_impact_range.cypher
// Goal: Find tasks that are affected by a selected task.
//
// Impact range:
// tasks that directly or indirectly depend on the selected task.

// What is impacted by DB Design?
MATCH (affected:Task)-[:DEPENDS_ON*]->(:Task {id: "db-design"})
RETURN DISTINCT affected.id, affected.title, affected.status
ORDER BY affected.id;

// What is impacted by API Implementation?
MATCH (affected:Task)-[:DEPENDS_ON*]->(:Task {id: "api-implementation"})
RETURN DISTINCT affected.id, affected.title, affected.status
ORDER BY affected.id;

// Visualize all paths impacted by DB Design.
MATCH path = (affected:Task)-[:DEPENDS_ON*]->(:Task {id: "db-design"})
RETURN path;

