package com.example.studentevaluation.exception;

/**
 * A minimal, consistent JSON error body returned by the REST API.
 */
public record ApiError(int status, String error, String message) {
}
