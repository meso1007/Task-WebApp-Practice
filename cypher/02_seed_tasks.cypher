// 02_seed_tasks.cypher
// Goal: Create sample Task nodes.

MERGE (db:Task {id: "db-design"})
SET
  db.title = "DB Design",
  db.description = "Design the task graph model in Neo4j",
  db.status = "TODO",
  db.createdAt = coalesce(db.createdAt, datetime()),
  db.updatedAt = datetime();

MERGE (api:Task {id: "api-implementation"})
SET
  api.title = "API Implementation",
  api.description = "Implement task APIs with Spring Boot",
  api.status = "TODO",
  api.createdAt = coalesce(api.createdAt, datetime()),
  api.updatedAt = datetime();

MERGE (frontend:Task {id: "frontend-implementation"})
SET
  frontend.title = "Frontend Implementation",
  frontend.description = "Implement task UI with Nuxt",
  frontend.status = "TODO",
  frontend.createdAt = coalesce(frontend.createdAt, datetime()),
  frontend.updatedAt = datetime();

MERGE (testing:Task {id: "testing"})
SET
  testing.title = "Testing",
  testing.description = "Test task dependency behavior",
  testing.status = "TODO",
  testing.createdAt = coalesce(testing.createdAt, datetime()),
  testing.updatedAt = datetime();

MERGE (release:Task {id: "release"})
SET
  release.title = "Release",
  release.description = "Release the first MVP",
  release.status = "TODO",
  release.createdAt = coalesce(release.createdAt, datetime()),
  release.updatedAt = datetime();

// Check created nodes.
MATCH (task:Task)
RETURN task.id, task.title, task.status
ORDER BY task.id;

