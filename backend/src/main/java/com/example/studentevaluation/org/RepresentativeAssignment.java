package com.example.studentevaluation.org;

/** A class representative's assignment to a class. */
public record RepresentativeAssignment(Long userId, String username, String fullName,
                                       Long classId, String classCode, String className) {
}
