package com.example.studentevaluation.org;

import com.example.studentevaluation.security.SecurityUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

/**
 * Returns the student list scoped to the caller's authority. This powers the
 * advisor/administrator student pickers for score and deduction entry while
 * keeping class-level data isolation intact.
 */
@RestController
@RequestMapping("/api/students")
public class StudentLookupController {

    private final StudentProfileRepository profileRepo;
    private final AssignmentRepository assignmentRepo;

    public StudentLookupController(StudentProfileRepository profileRepo, AssignmentRepository assignmentRepo) {
        this.profileRepo = profileRepo;
        this.assignmentRepo = assignmentRepo;
    }

    @GetMapping
    public List<StudentProfileInfo> listScoped() {
        var user = SecurityUtils.currentUser();
        if (user.getRoles().contains("ADMINISTRATOR")) {
            return profileRepo.findAll();
        }
        List<Long> classIds = new ArrayList<>();
        if (user.getRoles().contains("ADVISOR")) {
            assignmentRepo.findClassesByAdvisor(user.getId()).forEach(c -> classIds.add(c.id()));
        }
        if (user.getRoles().contains("CLASS_REPRESENTATIVE")) {
            assignmentRepo.findClassByRepresentative(user.getId()).ifPresent(c -> classIds.add(c.id()));
        }
        if (classIds.isEmpty()) {
            // A plain student sees only their own profile.
            return profileRepo.findByUserId(user.getId()).map(List::of).orElse(List.of());
        }
        return profileRepo.findForClasses(classIds);
    }
}
