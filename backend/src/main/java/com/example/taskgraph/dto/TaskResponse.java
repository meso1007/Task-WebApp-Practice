package com.example.taskgraph.dto;

import java.time.ZonedDateTime;

import com.example.taskgraph.domain.Task;
import com.example.taskgraph.domain.TaskStatus;

public record TaskResponse(
        String id,
        String title,
        String description,
        TaskStatus status,
        ZonedDateTime createdAt,
        ZonedDateTime updatedAt
) {
    public static TaskResponse from(Task task) {
        return new TaskResponse(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.getStatus(),
                task.getCreatedAt(),
                task.getUpdatedAt()
        );
    }
}
