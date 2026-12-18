package com.example.studentevaluation.org;

import com.example.studentevaluation.org.dto.AdvisorAssignmentRequest;
import com.example.studentevaluation.org.dto.RepresentativeAssignmentRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Administrator endpoints for representative and advisor assignments. */
@RestController
@RequestMapping("/api/admin")
public class AssignmentAdminController {

    private final AssignmentService service;

    public AssignmentAdminController(AssignmentService service) {
        this.service = service;
    }

    // ---- class representatives ----

    @GetMapping("/representatives")
    public List<RepresentativeAssignment> listRepresentatives() {
        return service.listRepresentatives();
    }

    @PostMapping("/representatives")
    @ResponseStatus(HttpStatus.CREATED)
    public RepresentativeAssignment assignRepresentative(
            @Valid @RequestBody RepresentativeAssignmentRequest request) {
        return service.assignRepresentative(request.userId(), request.classId());
    }

    @DeleteMapping("/representatives/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeRepresentative(@PathVariable Long userId) {
        service.removeRepresentative(userId);
    }

    // ---- advisors ----

    @GetMapping("/advisors")
    public List<AdvisorAssignment> listAdvisors() {
        return service.listAdvisors();
    }

    @PostMapping("/advisors")
    @ResponseStatus(HttpStatus.CREATED)
    public AdvisorAssignment assignAdvisor(@Valid @RequestBody AdvisorAssignmentRequest request) {
        return service.assignAdvisor(request.advisorId(), request.classId());
    }

    @DeleteMapping("/advisors/{advisorId}/{classId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeAdvisor(@PathVariable Long advisorId, @PathVariable Long classId) {
        service.removeAdvisor(advisorId, classId);
    }
}
