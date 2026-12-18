package com.example.studentevaluation.org;

/** A class (cohort) within a major, with its major's code/name denormalised for display. */
public record ClassInfo(Long id, Long majorId, String majorCode, String majorName,
                        String code, String name) {
}
