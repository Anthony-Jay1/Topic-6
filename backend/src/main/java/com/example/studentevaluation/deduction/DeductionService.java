package com.example.studentevaluation.deduction;

import com.example.studentevaluation.deduction.dto.DeductionDecisionRequest;
import com.example.studentevaluation.deduction.dto.DeductionRequest;
import com.example.studentevaluation.exception.BadRequestException;
import com.example.studentevaluation.exception.NotFoundException;
import com.example.studentevaluation.org.AssignmentRepository;
import com.example.studentevaluation.org.ClassInfo;
import com.example.studentevaluation.org.StudentProfileRepository;
import com.example.studentevaluation.security.AppUserDetails;
import com.example.studentevaluation.security.SecurityUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Entry and confirmation of disciplinary deductions.
 *
 * <p>Advisors manage only their assigned classes; administrators manage all.
 * Deductions start PENDING_CONFIRMATION and must be CONFIRMED before they affect
 * a student's total. The confirm/reject transition is guarded by the status
 * column so a deduction cannot be decided twice.</p>
 */
@Service
public class DeductionService {

    private final DeductionRepository repo;
    private final AssignmentRepository assignmentRepo;
    private final StudentProfileRepository profileRepo;

    public DeductionService(DeductionRepository repo, AssignmentRepository assignmentRepo,
                            StudentProfileRepository profileRepo) {
        this.repo = repo;
        this.assignmentRepo = assignmentRepo;
        this.profileRepo = profileRepo;
    }

    public DeductionRecord create(AppUserDetails operator, DeductionRequest request) {
        requireAdminOrAdvisorOfStudent(operator, request.studentId());
        return repo.insert(request.studentId(), request.periodId(), request.categoryId(),
                request.reason(), request.points(), operator.getId());
    }

    public DeductionRecord decide(AppUserDetails operator, Long id, DeductionDecisionRequest request) {
        DeductionRecord record = repo.findById(id)
                .orElseThrow(() -> new NotFoundException("Deduction not found: " + id));
        requireAdminOrAdvisorOfStudent(operator, record.studentId());
        String decision = request.decision().toUpperCase();
        String newStatus;
        switch (decision) {
            case "CONFIRM" -> newStatus = "CONFIRMED";
            case "REJECT" -> newStatus = "REJECTED";
            default -> throw new BadRequestException("Invalid decision: " + decision);
        }
        int updated = repo.decide(id, newStatus, operator.getId());
        if (updated == 0) {
            throw new BadRequestException("Deduction is not pending confirmation.");
        }
        return repo.findById(id).orElseThrow();
    }

    public List<DeductionRecord> list(AppUserDetails operator, String status, Long periodId) {
        if (operator.getRoles().contains("ADMINISTRATOR")) {
            return repo.findAll(status, periodId);
        }
        return repo.findForClasses(advisorClassIds(operator.getId()), status, periodId);
    }

    public List<DeductionRecord> mine(Long studentId) {
        return repo.findByStudent(studentId);
    }

    // ---- helpers ----

    private void requireAdminOrAdvisorOfStudent(AppUserDetails operator, Long studentId) {
        if (operator.getRoles().contains("ADMINISTRATOR")) {
            return;
        }
        Long classId = profileRepo.findClassByStudent(studentId)
                .map(ClassInfo::id)
                .orElseThrow(() -> new BadRequestException("Student profile not found: " + studentId));
        if (!advisorClassIds(operator.getId()).contains(classId)) {
            throw new AccessDeniedException("You can only manage students in your assigned classes.");
        }
    }

    private List<Long> advisorClassIds(Long userId) {
        return assignmentRepo.findClassesByAdvisor(userId).stream().map(ClassInfo::id).toList();
    }
}
