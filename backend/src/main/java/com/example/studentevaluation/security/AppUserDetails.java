package com.example.studentevaluation.security;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/**
 * Spring Security's representation of an authenticated user.
 *
 * <p>Implements {@link UserDetails} so Spring Security can use it in the
 * authentication flow, and adds application-specific fields (database id,
 * full name, role codes) that the controllers and services need.
 *
 * <p>Authorities are returned as {@code ROLE_<CODE>}, e.g. {@code ROLE_ADMINISTRATOR}.
 * This is the format Spring Security's {@code hasRole(...)} / {@code @PreAuthorize}
 * checks expect.
 */
public class AppUserDetails implements UserDetails {

    private final Long id;
    private final String username;
    private final String password;
    private final String fullName;
    private final boolean enabled;
    private final List<String> roles;

    public AppUserDetails(Long id, String username, String password,
                          String fullName, boolean enabled, List<String> roles) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.fullName = fullName;
        this.enabled = enabled;
        this.roles = roles;
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public List<String> getRoles() {
        return roles;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return roles.stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                .toList();
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }
}
