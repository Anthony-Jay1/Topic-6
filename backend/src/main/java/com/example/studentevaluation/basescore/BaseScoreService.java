package com.example.studentevaluation.basescore;

import com.example.studentevaluation.basescore.dto.BaseScoreRequest;
import com.example.studentevaluation.exception.BadRequestException;
import com.example.studentevaluation.org.AssignmentRepository;
import com.example.studentevaluation.org.ClassInfo;
import com.example.studentevaluation.org.StudentProfileRepository;
import com.example.studentevaluation.security.AppUserDetails;
import com.example.studentevaluation.security.SecurityUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Entry and retrieval of base academic scores.
 *
 * <p>Advisors may only manage students in classes they are assigned to;
 * administrators may manage all. Students read only their own score.</p>
 */
@Service
public class BaseScoreService {

    private final BaseScoreRepository repo;
    private final AssignmentRepository assignmentRepo;
    private final StudentProfileRepository profileRepo;

    public BaseScoreService(BaseScoreRepository repo, AssignmentRepository assignmentRepo,
                            StudentProfileRepository profileRepo) {
        this.repo = repo;
        this.assignmentRepo = assignmentRepo;
        this.profileRepo = profileRepo;
    }

    public BaseScore upsert(AppUserDetails operator, BaseScoreRequest request) {
        requireAdminOrAdvisorOfStudent(operator, request.studentId());
        repo.upsert(request.studentId(), request.periodId(), request.score(), operator.getId());
        return repo.findOne(request.studentId(), request.periodId()).orElseThrow();
    }

    public List<BaseScore> list(AppUserDetails operator, Long periodId) {
        if (operator.getRoles().contains("ADMINISTRATOR")) {
            return repo.findAll(periodId);
        }
        return repo.findForClasses(advisorClassIds(operator.getId()), periodId);
    }

    public List<BaseScore> mine(Long studentId) {
        return repo.findByStudent(studentId);
    }

    // ---- helpers ----

    private void requireAdminOrAdvisorOfStudent(AppUserDetails operator, Long studentId) {
        if (operator.getRoles().contains("ADMINISTRATOR")) {
            return;
        }
        Long classId = profileRepo.findClassByStudent(studentId)
                .map(ClassInfo::id)
                .orElseThrow(() -> new BadRequestException(
                        "Student profile not found: " + studentId));
        if (!advisorClassIds(operator.getId()).contains(classId)) {
            throw new AccessDeniedException("You can only manage students in your assigned classes.");
        }
    }

    private List<Long> advisorClassIds(Long userId) {
        return assignmentRepo.findClassesByAdvisor(userId).stream().map(ClassInfo::id).toList();
    }
}
