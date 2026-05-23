// 04_available_tasks.cypher
// Goal: Find tasks that can be worked on now.
//
// Available task condition:
// 1. task.status is not DONE
// 2. all direct dependencies are DONE

MATCH (task:Task)
WHERE task.status <> "DONE"
AND NOT EXISTS {
  MATCH (task)-[:DEPENDS_ON]->(dependency:Task)
  WHERE dependency.status <> "DONE"
}
RETURN task.id, task.title, task.status
ORDER BY task.id;

// Try changing DB Design to DONE and run the available-task query again.
MATCH (task:Task {id: "db-design"})
SET task.status = "DONE",
    task.updatedAt = datetime()
RETURN task.id, task.title, task.status;

MATCH (task:Task)
WHERE task.status <> "DONE"
AND NOT EXISTS {
  MATCH (task)-[:DEPENDS_ON]->(dependency:Task)
  WHERE dependency.status <> "DONE"
}
RETURN task.id, task.title, task.status
ORDER BY task.id;

