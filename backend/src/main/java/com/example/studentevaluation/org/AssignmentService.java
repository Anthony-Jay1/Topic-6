package com.example.studentevaluation.org;

import com.example.studentevaluation.exception.BadRequestException;
import com.example.studentevaluation.exception.NotFoundException;
import com.example.studentevaluation.user.UserAdminRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Business logic for class-representative and advisor assignments. */
@Service
public class AssignmentService {

    private final AssignmentRepository repo;
    private final OrgRepository orgRepo;
    private final UserAdminRepository userRepo;

    public AssignmentService(AssignmentRepository repo, OrgRepository orgRepo,
                             UserAdminRepository userRepo) {
        this.repo = repo;
        this.orgRepo = orgRepo;
        this.userRepo = userRepo;
    }

    public List<RepresentativeAssignment> listRepresentatives() {
        return repo.findAllRepresentatives();
    }

    @Transactional
    public RepresentativeAssignment assignRepresentative(Long userId, Long classId) {
        requireUser(userId);
        requireRole(userId, "CLASS_REPRESENTATIVE");
        requireClass(classId);
        // class_id is UNIQUE: the DB rejects a second representative for the same class (HTTP 409).
        repo.insertRepresentative(userId, classId);
        return repo.findAllRepresentatives().stream()
                .filter(a -> a.userId().equals(userId))
                .findFirst().orElseThrow();
    }

    @Transactional
    public void removeRepresentative(Long userId) {
        requireUser(userId);
        repo.deleteRepresentative(userId);
    }

    public List<AdvisorAssignment> listAdvisors() {
        return repo.findAllAdvisors();
    }

    @Transactional
    public AdvisorAssignment assignAdvisor(Long advisorId, Long classId) {
        requireUser(advisorId);
        requireRole(advisorId, "ADVISOR");
        requireClass(classId);
        repo.insertAdvisor(advisorId, classId);
        return repo.findAllAdvisors().stream()
                .filter(a -> a.advisorId().equals(advisorId) && a.classId().equals(classId))
                .findFirst().orElseThrow();
    }

    @Transactional
    public void removeAdvisor(Long advisorId, Long classId) {
        requireUser(advisorId);
        repo.deleteAdvisor(advisorId, classId);
    }

    private void requireUser(Long userId) {
        userRepo.findUserById(userId)
                .orElseThrow(() -> new NotFoundException("User not found: " + userId));
    }

    private void requireRole(Long userId, String roleCode) {
        if (!repo.userHasRole(userId, roleCode)) {
            throw new BadRequestException("The user must have the " + roleCode + " role.");
        }
    }

    private void requireClass(Long classId) {
        orgRepo.findClassById(classId)
                .orElseThrow(() -> new NotFoundException("Class not found: " + classId));
    }
}
