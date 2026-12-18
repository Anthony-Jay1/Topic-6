package com.example.studentevaluation.auth;

/**
 * Request body for the login endpoint. Jackson maps the JSON keys
 * {@code username} and {@code password} onto this record's components.
 */
public record LoginRequest(String username, String password) {
}
