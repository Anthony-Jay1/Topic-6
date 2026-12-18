package com.example.studentevaluation.org;

import com.example.studentevaluation.exception.BadRequestException;
import com.example.studentevaluation.exception.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Business logic for majors and classes. Deletes are guarded so a parent record
 * with children cannot be removed; the database foreign keys are a second line
 * of defence.
 */
@Service
public class OrgService {

    private final OrgRepository repo;

    public OrgService(OrgRepository repo) {
        this.repo = repo;
    }

    public List<Major> listMajors() {
        return repo.findAllMajors();
    }

    @Transactional
    public Major createMajor(String code, String name) {
        Long id = repo.insertMajor(code, name);
        return repo.findMajorById(id).orElseThrow();
    }

    @Transactional
    public Major updateMajor(Long id, String code, String name) {
        requireMajor(id);
        repo.updateMajor(id, code, name);
        return repo.findMajorById(id).orElseThrow();
    }

    @Transactional
    public void deleteMajor(Long id) {
        requireMajor(id);
        if (repo.countClassesByMajor(id) > 0) {
            throw new BadRequestException("Cannot delete major: it still has classes.");
        }
        repo.deleteMajor(id);
    }

    public List<ClassInfo> listClasses() {
        return repo.findAllClasses();
    }

    @Transactional
    public ClassInfo createClass(Long majorId, String code, String name) {
        requireMajor(majorId);
        Long id = repo.insertClass(majorId, code, name);
        return repo.findClassById(id).orElseThrow();
    }

    @Transactional
    public ClassInfo updateClass(Long id, Long majorId, String code, String name) {
        requireClass(id);
        requireMajor(majorId);
        repo.updateClass(id, majorId, code, name);
        return repo.findClassById(id).orElseThrow();
    }

    @Transactional
    public void deleteClass(Long id) {
        requireClass(id);
        if (repo.countStudentProfilesByClass(id) > 0 || repo.countAssignmentsByClass(id) > 0) {
            throw new BadRequestException(
                    "Cannot delete class: it has students or reviewer assignments.");
        }
        repo.deleteClass(id);
    }

    private void requireMajor(Long id) {
        repo.findMajorById(id).orElseThrow(() -> new NotFoundException("Major not found: " + id));
    }

    private void requireClass(Long id) {
        repo.findClassById(id).orElseThrow(() -> new NotFoundException("Class not found: " + id));
    }
}
