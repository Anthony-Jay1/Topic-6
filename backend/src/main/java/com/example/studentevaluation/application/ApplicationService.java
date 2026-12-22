package com.example.studentevaluation.application;

import com.example.studentevaluation.application.dto.CreateApplicationRequest;
import com.example.studentevaluation.application.dto.UpdateApplicationRequest;
import com.example.studentevaluation.category.CategoryRepository;
import com.example.studentevaluation.exception.BadRequestException;
import com.example.studentevaluation.exception.ConflictException;
import com.example.studentevaluation.exception.NotFoundException;
import com.example.studentevaluation.org.StudentProfileRepository;
import com.example.studentevaluation.period.PeriodRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

/**
 * The application lifecycle. Transitions are explicit and validated, so no
 * status can be skipped:
 *
 * <pre>
 * DRAFT ──submit──▶ PENDING_FIRST_REVIEW ──rep APPROVE──▶ PENDING_SECOND_REVIEW
 *   ▲                     │  ▲                                  │
 *   │                     │ rep RETURN                          │ advisor CONFIRM
 *   └────── resubmit ─────┘                                    ▼
 *                                                           APPROVED
 * </pre>
 *
 * Concurrency is handled with an optimistic {@code version} column: every update
 * is guarded by {@code WHERE version = ?}, and a zero-row result is surfaced as
 * HTTP 409 so two reviewers cannot both act on the same stale copy.
 */
@Service
public class ApplicationService {

    private static final Set<String> EDITABLE_STATUSES = Set.of("DRAFT", "RETURNED_TO_STUDENT");

    private final ApplicationRepository repo;
    private final ApplicationEventRepository eventRepo;
    private final StudentProfileRepository profileRepo;
    private final CategoryRepository categoryRepo;
    private final PeriodRepository periodRepo;

    public ApplicationService(ApplicationRepository repo, ApplicationEventRepository eventRepo,
                              StudentProfileRepository profileRepo,
                              CategoryRepository categoryRepo, PeriodRepository periodRepo) {
        this.repo = repo;
        this.eventRepo = eventRepo;
        this.profileRepo = profileRepo;
        this.categoryRepo = categoryRepo;
        this.periodRepo = periodRepo;
    }

    public List<BonusApplication> listMine(Long studentId) {
        return repo.findByStudent(studentId);
    }

    public BonusApplication getMine(Long id, Long studentId) {
        return repo.findById(id)
                .filter(a -> a.studentId().equals(studentId))
                .orElseThrow(() -> new NotFoundException("Application not found: " + id));
    }

    @Transactional
    public BonusApplication create(Long studentId, CreateApplicationRequest request) {
        requireProfile(studentId);
        requireOpenPeriod(request.periodId());
        requireActiveRule(request.ruleId());
        Long id = repo.insert(studentId, request.periodId(), request.ruleId(),
                request.title(), request.description(), request.requestedPoints());
        return repo.findById(id).orElseThrow();
    }

    @Transactional
    public BonusApplication update(Long id, Long studentId, UpdateApplicationRequest request) {
        BonusApplication app = getMine(id, studentId);
        if (!EDITABLE_STATUSES.contains(app.status())) {
            throw new BadRequestException("Only draft or returned applications can be edited.");
        }
        requireActiveRule(request.ruleId());
        int updated = repo.updateContent(id, request.ruleId(), request.title(), request.description(),
                request.requestedPoints(), app.version());
        if (updated == 0) {
            throw new ConflictException("The application was modified by another request.");
        }
        return repo.findById(id).orElseThrow();
    }

    @Transactional
    public BonusApplication submit(Long id, Long studentId) {
        BonusApplication app = getMine(id, studentId);
        int updated;
        String action;
        int revisionNo;
        if ("DRAFT".equals(app.status())) {
            updated = repo.submit(id, app.version());
            action = "SUBMITTED";
            revisionNo = app.revisionNo();
        } else if ("RETURNED_TO_STUDENT".equals(app.status())) {
            updated = repo.resubmit(id, app.version());
            action = "RESUBMITTED";
            revisionNo = app.revisionNo() + 1;
        } else {
            throw new BadRequestException("Cannot submit an application in status " + app.status());
        }
        if (updated == 0) {
            throw new ConflictException("The application was modified by another request.");
        }
        // Immutable audit event (CR-6B): record the student's action + timestamp.
        eventRepo.insert(id, studentId, action, revisionNo);
        return repo.findById(id).orElseThrow();
    }

    @Transactional
    public void delete(Long id, Long studentId) {
        BonusApplication app = getMine(id, studentId);
        if (!"DRAFT".equals(app.status())) {
            throw new BadRequestException("Only draft applications can be deleted.");
        }
        repo.delete(id);
    }

    private void requireProfile(Long studentId) {
        profileRepo.findByUserId(studentId)
                .orElseThrow(() -> new BadRequestException(
                        "You must have a student profile to submit applications."));
    }

    private void requireOpenPeriod(Long periodId) {
        var period = periodRepo.findById(periodId)
                .orElseThrow(() -> new NotFoundException("Evaluation period not found: " + periodId));
        if (!"OPEN".equals(period.status())) {
            throw new BadRequestException("The evaluation period is not open.");
        }
    }

    private void requireActiveRule(Long ruleId) {
        var rule = categoryRepo.findRuleById(ruleId)
                .orElseThrow(() -> new NotFoundException("Scoring rule not found: " + ruleId));
        if (!rule.active()) {
            throw new BadRequestException("The scoring rule is not active.");
        }
    }
}
