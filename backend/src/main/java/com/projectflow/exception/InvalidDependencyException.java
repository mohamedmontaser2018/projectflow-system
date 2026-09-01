package com.projectflow.exception;

/**
 * Thrown when a dependency edit is structurally invalid for reasons other than a cycle
 * (e.g. self-dependency, duplicate edge, unknown task).
 */
public class InvalidDependencyException extends RuntimeException {
    public InvalidDependencyException(String message) {
        super(message);
    }
}
