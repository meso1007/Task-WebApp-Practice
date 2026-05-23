package com.example.taskgraph.controller;

import java.net.URI;
import java.util.List;

import com.example.taskgraph.dto.CreateTaskRequest;
import com.example.taskgraph.dto.TaskResponse;
import com.example.taskgraph.dto.UpdateTaskStatusRequest;
import com.example.taskgraph.service.TaskService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @PostMapping
    public ResponseEntity<TaskResponse> createTask(@Valid @RequestBody CreateTaskRequest request) {
        TaskResponse response = taskService.createTask(request);
        return ResponseEntity
                .created(URI.create("/api/tasks/" + response.id()))
                .body(response);
    }

    @GetMapping
    public List<TaskResponse> getAllTasks() {
        return taskService.getAllTasks();
    }

    @GetMapping("/{taskId}")
    public TaskResponse getTask(@PathVariable String taskId) {
        return taskService.getTask(taskId);
    }

    @PatchMapping("/{taskId}/status")
    public TaskResponse updateStatus(
            @PathVariable String taskId,
            @Valid @RequestBody UpdateTaskStatusRequest request
    ) {
        return taskService.updateStatus(taskId, request);
    }

    @PostMapping("/{taskId}/dependencies/{dependencyId}")
    public ResponseEntity<Void> addDependency(
            @PathVariable String taskId,
            @PathVariable String dependencyId
    ) {
        taskService.addDependency(taskId, dependencyId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{taskId}/dependencies/{dependencyId}")
    public ResponseEntity<Void> deleteDependency(
            @PathVariable String taskId,
            @PathVariable String dependencyId
    ) {
        taskService.deleteDependency(taskId, dependencyId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/available")
    public List<TaskResponse> getAvailableTasks() {
        return taskService.getAvailableTasks();
    }

    @GetMapping("/{taskId}/blocked-reasons")
    public List<TaskResponse> getBlockedReasons(@PathVariable String taskId) {
        return taskService.getBlockedReasons(taskId);
    }

    @GetMapping("/{taskId}/impact")
    public List<TaskResponse> getImpactRange(@PathVariable String taskId) {
        return taskService.getImpactRange(taskId);
    }
}

