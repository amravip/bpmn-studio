package com.bpmnstudio.cli;

/** Thrown for bad arguments, unknown runtimes, missing or unreadable inputs (exit code 2). */
final class UsageException extends Exception {

    private static final long serialVersionUID = 1L;

    UsageException(String message) {
        super(message);
    }
}
