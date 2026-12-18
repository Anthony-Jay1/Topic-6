package com.example.studentevaluation.basescore;

import com.example.studentevaluation.basescore.dto.BaseScoreRequest;
import com.example.studentevaluation.security.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Endpoints for base score entry (advisor/admin) and self-service read (student). */
@RestController
@RequestMapping("/api/scores")
public class BaseScoreController {

    private final BaseScoreService service;

    public BaseScoreController(BaseScoreService service) {
        this.service = service;
    }

    @GetMapping
    public List<BaseScore> list(@RequestParam(required = false) Long periodId) {
        return service.list(SecurityUtils.currentUser(), periodId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BaseScore upsert(@Valid @RequestBody BaseScoreRequest request) {
        return service.upsert(SecurityUtils.currentUser(), request);
    }

    @GetMapping("/mine")
    public List<BaseScore> mine() {
        return service.mine(SecurityUtils.currentUser().getId());
    }
}
