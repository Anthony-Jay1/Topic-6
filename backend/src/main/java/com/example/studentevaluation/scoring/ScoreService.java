package com.example.studentevaluation.scoring;

import com.example.studentevaluation.exception.NotFoundException;
import com.example.studentevaluation.org.AssignmentRepository;
import com.example.studentevaluation.org.ClassInfo;
import com.example.studentevaluation.security.AppUserDetails;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Automated total calculation and ranking:
 * {@code total = base + approved bonus - confirmed deductions}.
 *
 * <p>Rows are sorted by total descending (student number as the deterministic
 * tie-breaker) and assigned standard competition ranks — equal totals share a
 * rank and the next distinct total gets the next position.</p>
 */
@Service
public class ScoreService {

    private final ScoreRepository repo;
    private final AssignmentRepository assignmentRepo;

    public ScoreService(ScoreRepository repo, AssignmentRepository assignmentRepo) {
        this.repo = repo;
        this.assignmentRepo = assignmentRepo;
    }

    public List<StudentScore> ranking(AppUserDetails operator, Long periodId) {
        List<StudentScore> rows;
        if (operator.getRoles().contains("ADMINISTRATOR")) {
            rows = repo.computeAll(periodId);
        } else {
            List<Long> classIds = advisorClassIds(operator.getId());
            if (classIds.isEmpty()) {
                throw new AccessDeniedException("Only advisors and administrators can view rankings.");
            }
            rows = repo.computeForClasses(classIds, periodId);
        }
        return rank(rows);
    }

    public StudentScore mine(Long studentId, Long periodId) {
        return repo.computeForStudent(studentId, periodId)
                .orElseThrow(() -> new NotFoundException(
                        "No score data for period " + periodId));
    }

    public List<StudentScore> majorRanking(AppUserDetails operator, Long majorId, Long periodId) {
        if (operator.getRoles().contains("ADMINISTRATOR")) {
            return rank(repo.computeForMajor(majorId, periodId));
        }
        List<ClassInfo> classes = assignmentRepo.findClassesByAdvisor(operator.getId());
        boolean allowed = classes.stream().anyMatch(c -> c.majorId().equals(majorId));
        if (!allowed) {
            throw new AccessDeniedException("You can only view rankings for majors you advise.");
        }
        return rank(repo.computeForMajor(majorId, periodId));
    }

    private List<StudentScore> rank(List<StudentScore> rows) {
        rows.sort(Comparator.comparing(StudentScore::total).reversed()
                .thenComparing(StudentScore::studentNumber));
        List<StudentScore> out = new ArrayList<>(rows.size());
        int position = 0;
        int rank = 0;
        BigDecimal previousTotal = null;
        for (StudentScore s : rows) {
            position++;
            if (previousTotal == null || s.total().compareTo(previousTotal) != 0) {
                rank = position;
                previousTotal = s.total();
            }
            out.add(s.withRank(rank));
        }
        return out;
    }

    private List<Long> advisorClassIds(Long userId) {
        return assignmentRepo.findClassesByAdvisor(userId).stream().map(ClassInfo::id).toList();
    }
}
