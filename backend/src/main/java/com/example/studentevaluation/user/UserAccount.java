package com.example.studentevaluation.user;

import java.util.List;

/** A user account as shown to administrators (never includes the password hash). */
public record UserAccount(Long id, String username, String fullName, boolean enabled,
                          List<String> roles) {
}
