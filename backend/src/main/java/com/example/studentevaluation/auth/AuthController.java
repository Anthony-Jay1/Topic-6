package com.example.studentevaluation.auth;

import com.example.studentevaluation.security.AppUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Authentication-related REST endpoints.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    /**
     * Returns the CSRF token and, as a side effect, causes Spring Security's
     * {@code CookieCsrfTokenRepository} to write the {@code XSRF-TOKEN} cookie.
     * The frontend calls this once before login, then echoes the token back in
     * the {@code X-XSRF-TOKEN} header on every mutating request.
     */
    @GetMapping("/csrf")
    public CsrfToken csrf(CsrfToken token) {
        return token;
    }

    /**
     * Returns the currently authenticated user, or HTTP 401 if the session is
     * not authenticated. Used by the frontend to restore session state on a
     * page reload.
     */
    @GetMapping("/me")
    public CurrentUserResponse me(@AuthenticationPrincipal AppUserDetails user) {
        return new CurrentUserResponse(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getRoles());
    }
}
