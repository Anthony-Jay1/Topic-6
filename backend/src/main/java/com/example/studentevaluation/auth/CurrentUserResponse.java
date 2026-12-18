package com.example.studentevaluation.auth;

import java.util.List;

/**
 * The current user's details returned to the frontend after login or from
 * {@code GET /api/auth/me}. Never contains the password hash.
 */
public record CurrentUserResponse(Long id, String username, String fullName, List<String> roles) {
}
