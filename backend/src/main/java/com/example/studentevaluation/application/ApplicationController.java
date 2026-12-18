package com.example.studentevaluation.application;

import com.example.studentevaluation.application.dto.CreateApplicationRequest;
import com.example.studentevaluation.application.dto.UpdateApplicationRequest;
import com.example.studentevaluation.security.SecurityUtils;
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

/** Student endpoints for their own bonus-point applications. */
@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    private final ApplicationService service;

    public ApplicationController(ApplicationService service) {
        this.service = service;
    }

    @GetMapping("/mine")
    public List<BonusApplication> listMine() {
        return service.listMine(SecurityUtils.currentUser().getId());
    }

    @GetMapping("/{id}")
    public BonusApplication get(@PathVariable Long id) {
        return service.getMine(id, SecurityUtils.currentUser().getId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BonusApplication create(@Valid @RequestBody CreateApplicationRequest request) {
        return service.create(SecurityUtils.currentUser().getId(), request);
    }

    @PutMapping("/{id}")
    public BonusApplication update(@PathVariable Long id,
                                   @Valid @RequestBody UpdateApplicationRequest request) {
        return service.update(id, SecurityUtils.currentUser().getId(), request);
    }

    @PostMapping("/{id}/submit")
    public BonusApplication submit(@PathVariable Long id) {
        return service.submit(id, SecurityUtils.currentUser().getId());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id, SecurityUtils.currentUser().getId());
    }
}
