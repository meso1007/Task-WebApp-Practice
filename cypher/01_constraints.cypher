// 01_constraints.cypher
// Goal: Prepare the graph schema for Task nodes.

CREATE CONSTRAINT task_id_unique IF NOT EXISTS
FOR (task:Task)
REQUIRE task.id IS UNIQUE;

// Check constraints.
SHOW CONSTRAINTS;

