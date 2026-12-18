package com.example.studentevaluation.attachment;

import org.springframework.core.io.Resource;

/** A resolved file ready to be streamed back to the client. */
public record AttachmentDownload(Resource resource, String filename, String contentType) {
}
