// 99_cleanup.cypher
// Goal: Delete all Task nodes and DEPENDS_ON relationships for a clean retry.

MATCH (task:Task)
DETACH DELETE task;

// Check cleanup result.
MATCH (task:Task)
RETURN count(task) AS taskCount;

