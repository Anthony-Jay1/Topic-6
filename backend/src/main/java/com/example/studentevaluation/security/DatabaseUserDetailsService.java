package com.example.studentevaluation.security;

import com.example.studentevaluation.auth.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Loads a user from the database by username.
 *
 * <p>Spring Security calls {@link #loadUserByUsername(String)} during login.
 * By registering this bean, Spring Boot's security auto-configuration uses it
 * inside a {@code DaoAuthenticationProvider} together with our
 * {@code BCryptPasswordEncoder}, so the submitted plain-text password is
 * compared against the stored BCrypt hash automatically.
 */
@Service
public class DatabaseUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public DatabaseUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));
    }
}
