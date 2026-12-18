package com.example.studentevaluation.user;

import com.example.studentevaluation.exception.BadRequestException;
import com.example.studentevaluation.exception.NotFoundException;
import com.example.studentevaluation.security.AppUserDetails;
import com.example.studentevaluation.user.dto.CreateUserRequest;
import com.example.studentevaluation.user.dto.ResetPasswordRequest;
import com.example.studentevaluation.user.dto.UpdateUserRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Administrative user-account management. Passwords are always stored as BCrypt
 * hashes; the plain text is never persisted. The database UNIQUE constraint on
 * username is the backstop for duplicate usernames (surfaced as HTTP 409).
 */
@Service
public class UserAdminService {

    private final UserAdminRepository repo;
    private final PasswordEncoder passwordEncoder;

    public UserAdminService(UserAdminRepository repo, PasswordEncoder passwordEncoder) {
        this.repo = repo;
        this.passwordEncoder = passwordEncoder;
    }

    public List<UserAccount> listUsers() {
        return repo.findAllUsers();
    }

    public UserAccount getUser(Long id) {
        return repo.findUserById(id)
                .orElseThrow(() -> new NotFoundException("User not found: " + id));
    }

    public List<Role> listRoles() {
        return repo.findAllRoles();
    }

    @Transactional
    public UserAccount createUser(CreateUserRequest request) {
        String hash = passwordEncoder.encode(request.password());
        Long id = repo.insertUser(request.username(), hash, request.fullName());
        repo.insertUserRoles(id, resolveRoleIds(request.roles()));
        return repo.findUserById(id).orElseThrow();
    }

    @Transactional
    public UserAccount updateUser(Long id, UpdateUserRequest request) {
        requireUser(id);
        repo.updateUser(id, request.fullName(), request.enabled());
        repo.deleteUserRoles(id);
        repo.insertUserRoles(id, resolveRoleIds(request.roles()));
        return repo.findUserById(id).orElseThrow();
    }

    @Transactional
    public void resetPassword(Long id, ResetPasswordRequest request) {
        requireUser(id);
        repo.updatePassword(id, passwordEncoder.encode(request.newPassword()));
    }

    @Transactional
    public void deleteUser(Long id) {
        requireUser(id);
        preventSelfDeletion(id);
        if (repo.countReferencesToUser(id) > 0) {
            throw new BadRequestException(
                    "Cannot delete user: they have related records (profile, reviews, scores or assignments).");
        }
        repo.deleteUserRoles(id);
        repo.deleteUser(id);
    }

    private void preventSelfDeletion(Long id) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AppUserDetails current
                && current.getId().equals(id)) {
            throw new BadRequestException("You cannot delete your own account.");
        }
    }

    private void requireUser(Long id) {
        repo.findUserById(id).orElseThrow(() -> new NotFoundException("User not found: " + id));
    }

    /** Maps role codes to their ids, rejecting unknown codes with a clear message. */
    private List<Long> resolveRoleIds(List<String> roleCodes) {
        Map<String, Long> byCode = repo.findAllRoles().stream()
                .collect(Collectors.toMap(Role::code, Role::id));
        List<Long> ids = new ArrayList<>();
        for (String code : roleCodes) {
            Long roleId = byCode.get(code);
            if (roleId == null) {
                throw new BadRequestException("Unknown role: " + code);
            }
            ids.add(roleId);
        }
        return ids;
    }
}
