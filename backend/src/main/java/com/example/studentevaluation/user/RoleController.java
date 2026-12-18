package com.example.studentevaluation.user;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Administrator endpoint listing the available roles (for role-assignment UI). */
@RestController
@RequestMapping("/api/admin/roles")
public class RoleController {

    private final UserAdminService service;

    public RoleController(UserAdminService service) {
        this.service = service;
    }

    @GetMapping
    public List<Role> listRoles() {
        return service.listRoles();
    }
}
