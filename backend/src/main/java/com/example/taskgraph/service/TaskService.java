package com.example.taskgraph.service;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

import com.example.taskgraph.domain.Task;
import com.example.taskgraph.domain.TaskStatus;
import com.example.taskgraph.dto.CreateTaskRequest;
import com.example.taskgraph.dto.TaskResponse;
import com.example.taskgraph.dto.UpdateTaskStatusRequest;
import com.example.taskgraph.exception.CycleDependencyException;
import com.example.taskgraph.exception.SelfDependencyException;
import com.example.taskgraph.exception.TaskNotFoundException;
import com.example.taskgraph.repository.TaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class TaskService {

    private final TaskRepository taskRepository;

    public TaskService(TaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    public TaskResponse createTask(CreateTaskRequest request) {
        ZonedDateTime now = ZonedDateTime.now();
        Task task = new Task(
                "task_" + UUID.randomUUID(),
                request.title(),
                request.description(),
                TaskStatus.TODO,
                now,
                now
        );

        return TaskResponse.from(taskRepository.save(task));
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> getAllTasks() {
        return taskRepository.findAll()
                .stream()
                .map(TaskResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public TaskResponse getTask(String taskId) {
        return TaskResponse.from(findTask(taskId));
    }

    public TaskResponse updateStatus(String taskId, UpdateTaskStatusRequest request) {
        Task task = findTask(taskId);
        task.updateStatus(request.status());
        return TaskResponse.from(taskRepository.save(task));
    }

    public void addDependency(String taskId, String dependencyId) {
        ensureTaskExists(taskId);
        ensureTaskExists(dependencyId);

        if (taskId.equals(dependencyId)) {
            throw new SelfDependencyException();
        }

        if (taskRepository.wouldCreateCycle(taskId, dependencyId)) {
            throw new CycleDependencyException();
        }

        taskRepository.createDependency(taskId, dependencyId);
    }

    public void deleteDependency(String taskId, String dependencyId) {
        ensureTaskExists(taskId);
        ensureTaskExists(dependencyId);
        taskRepository.deleteDependency(taskId, dependencyId);
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> getAvailableTasks() {
        return taskRepository.findAvailableTasks()
                .stream()
                .map(TaskResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> getBlockedReasons(String taskId) {
        ensureTaskExists(taskId);
        return taskRepository.findBlockedReasons(taskId)
                .stream()
                .map(TaskResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> getImpactRange(String taskId) {
        ensureTaskExists(taskId);
        return taskRepository.findImpactRange(taskId)
                .stream()
                .map(TaskResponse::from)
                .toList();
    }

    private Task findTask(String taskId) {
        return taskRepository.findById(taskId)
                .orElseThrow(() -> new TaskNotFoundException(taskId));
    }

    private void ensureTaskExists(String taskId) {
        if (!taskRepository.existsById(taskId)) {
            throw new TaskNotFoundException(taskId);
        }
    }
}
