package com.example.studentevaluation.org;

import com.example.studentevaluation.org.dto.StudentProfileRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Administrator endpoints for student profiles (ADMINISTRATOR role required). */
@RestController
@RequestMapping("/api/admin/students")
public class StudentProfileAdminController {

    private final StudentProfileService service;

    public StudentProfileAdminController(StudentProfileService service) {
        this.service = service;
    }

    @GetMapping
    public List<StudentProfileInfo> listStudents() {
        return service.listStudents();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StudentProfileInfo createStudent(@Valid @RequestBody StudentProfileRequest request) {
        return service.createStudent(request.userId(), request.studentNumber(), request.classId());
    }

    @PutMapping("/{userId}")
    public StudentProfileInfo updateStudent(@PathVariable Long userId,
                                            @Valid @RequestBody StudentProfileRequest request) {
        return service.updateStudent(userId, request.studentNumber(), request.classId());
    }

    @DeleteMapping("/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteStudent(@PathVariable Long userId) {
        service.deleteStudent(userId);
    }
}
