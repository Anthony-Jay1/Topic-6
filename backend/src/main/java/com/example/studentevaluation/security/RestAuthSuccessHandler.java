package com.example.studentevaluation.security;

import com.example.studentevaluation.auth.CurrentUserResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

import java.io.IOException;

/**
 * Called after a successful login. Writes the authenticated user's details as
 * JSON (HTTP 200) instead of redirecting to a page, which is what the SPA needs.
 *
 * <p>Note: the session cookie ({@code JSESSIONID}) is set automatically by
 * Spring Security on the response; the frontend sends it back on later requests.
 */
public class RestAuthSuccessHandler implements AuthenticationSuccessHandler {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        AppUserDetails user = (AppUserDetails) authentication.getPrincipal();

        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType("application/json");
        objectMapper.writeValue(response.getWriter(),
                new CurrentUserResponse(user.getId(), user.getUsername(), user.getFullName(), user.getRoles()));
    }
}
