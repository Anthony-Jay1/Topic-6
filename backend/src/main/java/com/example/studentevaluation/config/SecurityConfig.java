package com.example.studentevaluation.config;

import com.example.studentevaluation.security.JsonLoginFilter;
import com.example.studentevaluation.security.RestAuthFailureHandler;
import com.example.studentevaluation.security.RestAuthSuccessHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;

/**
 * Central Spring Security configuration.
 *
 * <p>Design decisions:
 * <ul>
 *   <li><b>Session-based</b> authentication (a server-side {@code JSESSIONID}
 *       cookie), so state-changing requests are protected by <b>CSRF</b>.</li>
 *   <li><b>BCrypt</b> password hashing — hashes are never stored or compared in
 *       plain text.</li>
 *   <li>JSON login at {@code POST /api/auth/login} via {@link JsonLoginFilter}.</li>
 *   <li>Unauthenticated API calls receive HTTP 401 (not a redirect).</li>
 * </ul>
 */
@Configuration
public class SecurityConfig {

    /** BCrypt is a slow, salted, one-way hash — the right choice for passwords. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Exposes the global {@code AuthenticationManager}, which Spring Boot wires
     * with a {@code DaoAuthenticationProvider} that uses our
     * {@code DatabaseUserDetailsService} + {@code PasswordEncoder} beans.
     */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration)
            throws Exception {
        return configuration.getAuthenticationManager();
    }

    /**
     * Session-based security context. This is what makes authentication survive
     * across requests: the {@code SecurityContext} is stored in the HTTP session
     * and the browser holds a {@code JSESSIONID} cookie. (Spring Security 6's
     * default repository is request-scoped, which is stateless — not what we
     * want for a session-based application.)
     */
    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    /** The JSON login filter, wired with the manager and REST handlers. */
    @Bean
    public JsonLoginFilter jsonLoginFilter(AuthenticationManager authenticationManager,
                                           SecurityContextRepository securityContextRepository) {
        JsonLoginFilter filter = new JsonLoginFilter();
        filter.setAuthenticationManager(authenticationManager);
        filter.setFilterProcessesUrl("/api/auth/login");
        // Persist the authenticated context to the session (creates JSESSIONID).
        filter.setSecurityContextRepository(securityContextRepository);
        filter.setAuthenticationSuccessHandler(new RestAuthSuccessHandler());
        filter.setAuthenticationFailureHandler(new RestAuthFailureHandler());
        return filter;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, JsonLoginFilter jsonLoginFilter,
                                           SecurityContextRepository securityContextRepository)
            throws Exception {
        http
            // Load the SecurityContext from the session on every request.
            .securityContext(sc -> sc.securityContextRepository(securityContextRepository))
            // CSRF token is delivered as a readable cookie so the SPA can echo it
            // in the X-XSRF-TOKEN header. The non-XOR handler keeps the cookie and
            // header values identical, which is the standard SPA setup.
            .csrf(csrf -> csrf
                .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/login", "/api/auth/csrf", "/actuator/health", "/error")
                    .permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMINISTRATOR")
                .anyRequest().authenticated())
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                .accessDeniedHandler((request, response, accessDeniedException) -> {
                    response.setStatus(HttpStatus.FORBIDDEN.value());
                    response.setContentType("application/json");
                    response.getWriter().write(
                            "{\"error\":\"FORBIDDEN\",\"message\":\"Access denied\"}");
                }))
            .addFilterAt(jsonLoginFilter, UsernamePasswordAuthenticationFilter.class)
            .logout(logout -> logout
                .logoutUrl("/api/auth/logout")
                .logoutSuccessHandler((request, response, authentication) -> {
                    response.setStatus(HttpStatus.OK.value());
                    response.setContentType("application/json");
                    response.getWriter().write("{\"message\":\"Logged out\"}");
                })
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID", "XSRF-TOKEN"));

        return http.build();
    }
}
