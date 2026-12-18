package com.example.studentevaluation.org;

import com.example.studentevaluation.exception.BadRequestException;
import com.example.studentevaluation.exception.NotFoundException;
import com.example.studentevaluation.user.UserAdminRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Business logic for student profiles. */
@Service
public class StudentProfileService {

    private final StudentProfileRepository repo;
    private final OrgRepository orgRepo;
    private final UserAdminRepository userRepo;

    public StudentProfileService(StudentProfileRepository repo, OrgRepository orgRepo,
                                 UserAdminRepository userRepo) {
        this.repo = repo;
        this.orgRepo = orgRepo;
        this.userRepo = userRepo;
    }

    public List<StudentProfileInfo> listStudents() {
        return repo.findAll();
    }

    @Transactional
    public StudentProfileInfo createStudent(Long userId, String studentNumber, Long classId) {
        requireStudentRole(userId);
        requireClass(classId);
        if (repo.findByUserId(userId).isPresent()) {
            throw new BadRequestException("This user already has a student profile.");
        }
        repo.insert(userId, studentNumber, classId);
        return repo.findByUserId(userId).orElseThrow();
    }

    @Transactional
    public StudentProfileInfo updateStudent(Long userId, String studentNumber, Long classId) {
        requireProfile(userId);
        requireClass(classId);
        repo.update(userId, studentNumber, classId);
        return repo.findByUserId(userId).orElseThrow();
    }

    @Transactional
    public void deleteStudent(Long userId) {
        requireProfile(userId);
        if (repo.countReferences(userId) > 0) {
            throw new BadRequestException(
                    "Cannot delete profile: the student has applications, scores or deductions.");
        }
        repo.delete(userId);
    }

    private void requireStudentRole(Long userId) {
        var user = userRepo.findUserById(userId)
                .orElseThrow(() -> new NotFoundException("User not found: " + userId));
        if (!user.roles().contains("STUDENT")) {
            throw new BadRequestException("The user must have the STUDENT role.");
        }
    }

    private void requireProfile(Long userId) {
        repo.findByUserId(userId)
                .orElseThrow(() -> new NotFoundException("Student profile not found: " + userId));
    }

    private void requireClass(Long classId) {
        orgRepo.findClassById(classId)
                .orElseThrow(() -> new NotFoundException("Class not found: " + classId));
    }
}
