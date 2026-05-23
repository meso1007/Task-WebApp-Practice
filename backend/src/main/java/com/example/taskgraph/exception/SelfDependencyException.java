package com.example.taskgraph.exception;

public class SelfDependencyException extends RuntimeException {

    public SelfDependencyException() {
        super("Task cannot depend on itself");
    }
}

