package com.example.studentevaluation.org;

import com.example.studentevaluation.exception.NotFoundException;
import com.example.studentevaluation.security.SecurityUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Read-only endpoints that return the *currently authenticated* user's own
 * organization scope. This is the core of data isolation: each role sees only
 * the class(es) it is assigned to, never the whole organisation.
 */
@RestController
@RequestMapping("/api/org")
public class MyOrgController {

    private final OrgRepository orgRepo;
    private final AssignmentRepository assignmentRepo;
    private final StudentProfileRepository profileRepo;

    public MyOrgController(OrgRepository orgRepo, AssignmentRepository assignmentRepo,
                           StudentProfileRepository profileRepo) {
        this.orgRepo = orgRepo;
        this.assignmentRepo = assignmentRepo;
        this.profileRepo = profileRepo;
    }

    /** The classes the current user is authorised to see. */
    @GetMapping("/my-classes")
    public List<ClassInfo> myClasses() {
        var user = SecurityUtils.currentUser();
        List<String> roles = user.getRoles();

        if (roles.contains("ADMINISTRATOR")) {
            return orgRepo.findAllClasses();
        }

        List<ClassInfo> result = new ArrayList<>();
        if (roles.contains("ADVISOR")) {
            result.addAll(assignmentRepo.findClassesByAdvisor(user.getId()));
        }

        Optional<ClassInfo> own = roles.contains("CLASS_REPRESENTATIVE")
                ? assignmentRepo.findClassByRepresentative(user.getId())
                : roles.contains("STUDENT")
                        ? profileRepo.findClassByStudent(user.getId())
                        : Optional.empty();

        own.ifPresent(ownClass -> {
            if (result.stream().noneMatch(c -> c.id().equals(ownClass.id()))) {
                result.add(ownClass);
            }
        });
        return result;
    }

    /** The current student's own profile (for STUDENT / CLASS_REPRESENTATIVE users). */
    @GetMapping("/my-profile")
    public StudentProfileInfo myProfile() {
        var user = SecurityUtils.currentUser();
        return profileRepo.findByUserId(user.getId())
                .orElseThrow(() -> new NotFoundException("No student profile for the current user"));
    }
}
