package com.example.studentevaluation.security;

import com.example.studentevaluation.auth.LoginRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.io.IOException;

/**
 * Replaces Spring Security's default form-login filter with one that reads the
 * credentials from a JSON request body instead of HTML form fields.
 *
 * <p>The Vue frontend sends {@code POST /api/auth/login} with a body like
 * {@code {"username": "student", "password": "Student@123"}}. This filter
 * parses that JSON, builds an {@link UsernamePasswordAuthenticationToken} and
 * delegates to the {@code AuthenticationManager}, which runs the
 * {@code DaoAuthenticationProvider} (user lookup + BCrypt check).
 */
public class JsonLoginFilter extends UsernamePasswordAuthenticationFilter {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public Authentication attemptAuthentication(HttpServletRequest request,
                                                HttpServletResponse response)
            throws AuthenticationException {
        try {
            LoginRequest body = objectMapper.readValue(request.getInputStream(), LoginRequest.class);
            String username = body.username() == null ? "" : body.username();
            String password = body.password() == null ? "" : body.password();

            UsernamePasswordAuthenticationToken authRequest =
                    new UsernamePasswordAuthenticationToken(username, password);

            // Copies the remote address / session id into the token for auditing.
            setDetails(request, authRequest);

            return this.getAuthenticationManager().authenticate(authRequest);
        } catch (IOException e) {
            // A malformed body is treated as an authentication failure, not a
            // 500 error, so the failure handler returns a clean 401 JSON.
            throw new AuthenticationServiceException("Could not parse login request", e);
        }
    }
}
