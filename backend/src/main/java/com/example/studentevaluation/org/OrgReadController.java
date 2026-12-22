package com.example.studentevaluation.org;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Read-only reference data available to any authenticated user. Used by the
 * major-level ranking view to populate its major selector without exposing the
 * admin-only management endpoints.
 */
@RestController
@RequestMapping("/api")
public class OrgReadController {

    private final OrgRepository repo;

    public OrgReadController(OrgRepository repo) {
        this.repo = repo;
    }

    @GetMapping("/majors")
    public List<Major> listMajors() {
        return repo.findAllMajors();
    }
}
