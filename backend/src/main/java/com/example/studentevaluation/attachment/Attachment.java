package com.example.studentevaluation.attachment;

import java.time.LocalDateTime;

/** Metadata for an uploaded file attached to a bonus-point application. */
public record Attachment(Long id, Long applicationId, String originalFilename,
                         String storagePath, String contentType, Long fileSize,
                         LocalDateTime uploadedAt) {
}
