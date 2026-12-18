package com.example.studentevaluation.review;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** An immutable record of a single review decision (part of the audit trail). */
public record ReviewRecord(Long id, Long applicationId, Long reviewerId, String reviewerName,
                           int revisionNo, int reviewTier, String decision, String comments,
                           BigDecimal confirmedPoints, LocalDateTime reviewedAt) {
}
