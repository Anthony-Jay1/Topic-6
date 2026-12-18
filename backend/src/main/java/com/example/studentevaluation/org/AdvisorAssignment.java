package com.example.studentevaluation.org;

/** An advisor's assignment to a class. */
public record AdvisorAssignment(Long advisorId, String username, String fullName,
                                Long classId, String classCode, String className) {
}
