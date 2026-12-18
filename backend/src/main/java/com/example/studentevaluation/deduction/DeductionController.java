package com.example.studentevaluation.deduction;

import com.example.studentevaluation.deduction.dto.DeductionDecisionRequest;
import com.example.studentevaluation.deduction.dto.DeductionRequest;
import com.example.studentevaluation.security.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Endpoints for deduction entry/confirmation (advisor/admin) and self-service read (student). */
@RestController
@RequestMapping("/api/deductions")
public class DeductionController {

    private final DeductionService service;

    public DeductionController(DeductionService service) {
        this.service = service;
    }

    @GetMapping
    public List<DeductionRecord> list(@RequestParam(required = false) String status,
                                      @RequestParam(required = false) Long periodId) {
        return service.list(SecurityUtils.currentUser(), status, periodId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DeductionRecord create(@Valid @RequestBody DeductionRequest request) {
        return service.create(SecurityUtils.currentUser(), request);
    }

    @PostMapping("/{id}/decision")
    public DeductionRecord decide(@PathVariable Long id,
                                  @Valid @RequestBody DeductionDecisionRequest request) {
        return service.decide(SecurityUtils.currentUser(), id, request);
    }

    @GetMapping("/mine")
    public List<DeductionRecord> mine() {
        return service.mine(SecurityUtils.currentUser().getId());
    }
}
