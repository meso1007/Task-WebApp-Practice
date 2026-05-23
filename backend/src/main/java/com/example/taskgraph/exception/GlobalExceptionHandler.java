package com.example.taskgraph.exception;

import com.example.taskgraph.dto.ErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(TaskNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleTaskNotFound(TaskNotFoundException exception) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse("TASK_NOT_FOUND", exception.getMessage()));
    }

    @ExceptionHandler(SelfDependencyException.class)
    public ResponseEntity<ErrorResponse> handleSelfDependency(SelfDependencyException exception) {
        return ResponseEntity
                .badRequest()
                .body(new ErrorResponse("SELF_DEPENDENCY", exception.getMessage()));
    }

    @ExceptionHandler(CycleDependencyException.class)
    public ResponseEntity<ErrorResponse> handleCycleDependency(CycleDependencyException exception) {
        return ResponseEntity
                .badRequest()
                .body(new ErrorResponse("CYCLIC_DEPENDENCY", exception.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException exception) {
        return ResponseEntity
                .badRequest()
                .body(new ErrorResponse("VALIDATION_ERROR", "Request validation failed"));
    }
}

