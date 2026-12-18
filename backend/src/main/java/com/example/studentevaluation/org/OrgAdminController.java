package com.example.studentevaluation.org;

import com.example.studentevaluation.org.dto.ClassRequest;
import com.example.studentevaluation.org.dto.MajorRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Administrator endpoints for managing majors and classes.
 * The whole {@code /api/admin/**} namespace requires the ADMINISTRATOR role
 * (configured in {@code SecurityConfig}).
 */
@RestController
@RequestMapping("/api/admin")
public class OrgAdminController {

    private final OrgService service;

    public OrgAdminController(OrgService service) {
        this.service = service;
    }

    // ---- majors ----

    @GetMapping("/majors")
    public List<Major> listMajors() {
        return service.listMajors();
    }

    @PostMapping("/majors")
    @ResponseStatus(HttpStatus.CREATED)
    public Major createMajor(@Valid @RequestBody MajorRequest request) {
        return service.createMajor(request.code(), request.name());
    }

    @PutMapping("/majors/{id}")
    public Major updateMajor(@PathVariable Long id, @Valid @RequestBody MajorRequest request) {
        return service.updateMajor(id, request.code(), request.name());
    }

    @DeleteMapping("/majors/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMajor(@PathVariable Long id) {
        service.deleteMajor(id);
    }

    // ---- classes ----

    @GetMapping("/classes")
    public List<ClassInfo> listClasses() {
        return service.listClasses();
    }

    @PostMapping("/classes")
    @ResponseStatus(HttpStatus.CREATED)
    public ClassInfo createClass(@Valid @RequestBody ClassRequest request) {
        return service.createClass(request.majorId(), request.code(), request.name());
    }

    @PutMapping("/classes/{id}")
    public ClassInfo updateClass(@PathVariable Long id, @Valid @RequestBody ClassRequest request) {
        return service.updateClass(id, request.majorId(), request.code(), request.name());
    }

    @DeleteMapping("/classes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteClass(@PathVariable Long id) {
        service.deleteClass(id);
    }
}
