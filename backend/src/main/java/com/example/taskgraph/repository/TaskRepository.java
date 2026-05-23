package com.example.taskgraph.repository;

import java.util.List;

import com.example.taskgraph.domain.Task;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;

public interface TaskRepository extends Neo4jRepository<Task, String> {

    @Query("""
            MATCH (task:Task {id: $taskId})
            MATCH (dependency:Task {id: $dependencyId})
            MERGE (task)-[:DEPENDS_ON]->(dependency)
            """)
    void createDependency(String taskId, String dependencyId);

    @Query("""
            MATCH (task:Task {id: $taskId})-[relationship:DEPENDS_ON]->(dependency:Task {id: $dependencyId})
            DELETE relationship
            """)
    void deleteDependency(String taskId, String dependencyId);

    @Query("""
            MATCH (task:Task {id: $taskId})
            MATCH (dependency:Task {id: $dependencyId})
            RETURN EXISTS {
              MATCH (dependency)-[:DEPENDS_ON*]->(task)
            }
            """)
    boolean wouldCreateCycle(String taskId, String dependencyId);

    @Query("""
            MATCH (task:Task)
            WHERE task.status <> "DONE"
            AND NOT EXISTS {
              MATCH (task)-[:DEPENDS_ON]->(dependency:Task)
              WHERE dependency.status <> "DONE"
            }
            RETURN task
            ORDER BY task.createdAt
            """)
    List<Task> findAvailableTasks();

    @Query("""
            MATCH (:Task {id: $taskId})-[:DEPENDS_ON]->(dependency:Task)
            WHERE dependency.status <> "DONE"
            RETURN dependency
            ORDER BY dependency.createdAt
            """)
    List<Task> findBlockedReasons(String taskId);

    @Query("""
            MATCH (affected:Task)-[:DEPENDS_ON*]->(:Task {id: $taskId})
            RETURN DISTINCT affected
            ORDER BY affected.createdAt
            """)
    List<Task> findImpactRange(String taskId);
}

