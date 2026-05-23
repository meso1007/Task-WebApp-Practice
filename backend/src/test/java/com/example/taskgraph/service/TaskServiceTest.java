package com.example.taskgraph.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;

import com.example.taskgraph.domain.Task;
import com.example.taskgraph.domain.TaskStatus;
import com.example.taskgraph.dto.CreateTaskRequest;
import com.example.taskgraph.dto.TaskResponse;
import com.example.taskgraph.dto.UpdateTaskStatusRequest;
import com.example.taskgraph.exception.CycleDependencyException;
import com.example.taskgraph.exception.SelfDependencyException;
import com.example.taskgraph.exception.TaskNotFoundException;
import com.example.taskgraph.repository.TaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    private TaskService taskService;

    @BeforeEach
    void setUp() {
        taskService = new TaskService(taskRepository);
    }

    @Test
    void createTaskCreatesTodoTask() {
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TaskResponse response = taskService.createTask(new CreateTaskRequest("API Implementation", "Implement task APIs"));

        assertThat(response.id()).startsWith("task_");
        assertThat(response.title()).isEqualTo("API Implementation");
        assertThat(response.description()).isEqualTo("Implement task APIs");
        assertThat(response.status()).isEqualTo(TaskStatus.TODO);

        ArgumentCaptor<Task> taskCaptor = ArgumentCaptor.forClass(Task.class);
        verify(taskRepository).save(taskCaptor.capture());
        assertThat(taskCaptor.getValue().getCreatedAt()).isNotNull();
        assertThat(taskCaptor.getValue().getUpdatedAt()).isNotNull();
    }

    @Test
    void updateStatusUpdatesExistingTask() {
        Task task = task("task-1", "DB Design", TaskStatus.TODO);
        when(taskRepository.findById("task-1")).thenReturn(Optional.of(task));
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TaskResponse response = taskService.updateStatus("task-1", new UpdateTaskStatusRequest(TaskStatus.DONE));

        assertThat(response.status()).isEqualTo(TaskStatus.DONE);
        verify(taskRepository).save(task);
    }

    @Test
    void getTaskThrowsWhenTaskDoesNotExist() {
        when(taskRepository.findById("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.getTask("missing"))
                .isInstanceOf(TaskNotFoundException.class)
                .hasMessage("Task not found: missing");
    }

    @Test
    void addDependencyCreatesDependency() {
        when(taskRepository.existsById("api")).thenReturn(true);
        when(taskRepository.existsById("db")).thenReturn(true);
        when(taskRepository.wouldCreateCycle("api", "db")).thenReturn(false);

        taskService.addDependency("api", "db");

        verify(taskRepository).createDependency("api", "db");
    }

    @Test
    void addDependencyRejectsMissingTask() {
        when(taskRepository.existsById("missing")).thenReturn(false);

        assertThatThrownBy(() -> taskService.addDependency("missing", "db"))
                .isInstanceOf(TaskNotFoundException.class)
                .hasMessage("Task not found: missing");

        verify(taskRepository, never()).createDependency(any(), any());
    }

    @Test
    void addDependencyRejectsSelfDependency() {
        when(taskRepository.existsById("task-1")).thenReturn(true);

        assertThatThrownBy(() -> taskService.addDependency("task-1", "task-1"))
                .isInstanceOf(SelfDependencyException.class)
                .hasMessage("Task cannot depend on itself");

        verify(taskRepository, never()).wouldCreateCycle(any(), any());
        verify(taskRepository, never()).createDependency(any(), any());
    }

    @Test
    void addDependencyRejectsCyclicDependency() {
        when(taskRepository.existsById("db")).thenReturn(true);
        when(taskRepository.existsById("release")).thenReturn(true);
        when(taskRepository.wouldCreateCycle("db", "release")).thenReturn(true);

        assertThatThrownBy(() -> taskService.addDependency("db", "release"))
                .isInstanceOf(CycleDependencyException.class)
                .hasMessage("This dependency creates a cycle");

        verify(taskRepository, never()).createDependency(any(), any());
    }

    @Test
    void getAvailableTasksMapsRepositoryResults() {
        when(taskRepository.findAvailableTasks()).thenReturn(List.of(
                task("db", "DB Design", TaskStatus.TODO),
                task("api", "API Implementation", TaskStatus.IN_PROGRESS)
        ));

        List<TaskResponse> responses = taskService.getAvailableTasks();

        assertThat(responses)
                .extracting(TaskResponse::id)
                .containsExactly("db", "api");
    }

    @Test
    void getBlockedReasonsChecksTaskAndMapsRepositoryResults() {
        when(taskRepository.existsById("testing")).thenReturn(true);
        when(taskRepository.findBlockedReasons("testing")).thenReturn(List.of(
                task("api", "API Implementation", TaskStatus.TODO)
        ));

        List<TaskResponse> responses = taskService.getBlockedReasons("testing");

        assertThat(responses).hasSize(1);
        assertThat(responses.getFirst().id()).isEqualTo("api");
    }

    @Test
    void getImpactRangeChecksTaskAndMapsRepositoryResults() {
        when(taskRepository.existsById("db")).thenReturn(true);
        when(taskRepository.findImpactRange("db")).thenReturn(List.of(
                task("api", "API Implementation", TaskStatus.TODO),
                task("release", "Release", TaskStatus.TODO)
        ));

        List<TaskResponse> responses = taskService.getImpactRange("db");

        assertThat(responses)
                .extracting(TaskResponse::id)
                .containsExactly("api", "release");
    }

    private static Task task(String id, String title, TaskStatus status) {
        ZonedDateTime now = ZonedDateTime.now();
        return new Task(id, title, title + " description", status, now, now);
    }
}

