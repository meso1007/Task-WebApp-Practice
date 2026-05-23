package com.example.taskgraph.domain;

import java.time.ZonedDateTime;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.neo4j.core.schema.Node;

@Node("Task")
public class Task {

    @Id
    private String id;

    @Version
    private Long version;

    private String title;

    private String description;

    private TaskStatus status;

    private ZonedDateTime createdAt;

    private ZonedDateTime updatedAt;

    public Task() {
    }

    public Task(String id, String title, String description, TaskStatus status, ZonedDateTime createdAt, ZonedDateTime updatedAt) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public ZonedDateTime getCreatedAt() {
        return createdAt;
    }

    public ZonedDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void updateStatus(TaskStatus status) {
        this.status = status;
        this.updatedAt = ZonedDateTime.now();
    }
}
