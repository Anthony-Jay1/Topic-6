package com.example.studentevaluation.exception;

/** Thrown when a concurrent update or an invalid state transition is detected; mapped to HTTP 409. */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
