package com.example.studentevaluation.review;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * A single entry in an application's merged audit timeline. {@code type} is
 * either {@code SUBMISSION} (the student's submit/resubmit) or {@code REVIEW}
 * (a first- or second-tier decision); {@code action} is the verb (e.g.
 * {@code SUBMITTED}, {@code RESUBMITTED}, {@code APPROVE}, {@code RETURN},
 * {@code CONFIRM}).
 */
public record TimelineEvent(String type, String actorName, String action, Integer reviewTier,
                            String comments, BigDecimal confirmedPoints, int revisionNo,
                            LocalDateTime at) {
}
