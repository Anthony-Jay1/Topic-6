package com.example.studentevaluation.org;

/** A student's profile joined with their user and class details. */
public record StudentProfileInfo(Long userId, String username, String fullName,
                                 String studentNumber, Long classId,
                                 String classCode, String className) {
}
