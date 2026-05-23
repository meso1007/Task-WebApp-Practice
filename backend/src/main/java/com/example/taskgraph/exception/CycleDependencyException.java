package com.example.taskgraph.exception;

public class CycleDependencyException extends RuntimeException {

    public CycleDependencyException() {
        super("This dependency creates a cycle");
    }
}

