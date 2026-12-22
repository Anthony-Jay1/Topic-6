package com.example.studentevaluation.application;

import java.time.LocalDateTime;

/**
 * An immutable record of a student's submit or resubmit action (part of the
 * CR-6B audit trail). Together with {@code review_records} it preserves the
 * full chronology: submission, first review, return, resubmission, second review.
 */
public record ApplicationEvent(Long id, Long applicationId, Long actorId, String actorName,
                               String action, int revisionNo, LocalDateTime occurredAt) {
}
