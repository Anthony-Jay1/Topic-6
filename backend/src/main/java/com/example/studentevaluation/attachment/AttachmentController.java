package com.example.studentevaluation.attachment;

import com.example.studentevaluation.security.SecurityUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

/** Endpoints for uploading, listing, downloading and deleting application evidence. */
@RestController
@RequestMapping("/api/applications/{applicationId}/attachments")
public class AttachmentController {

    private final AttachmentService service;

    public AttachmentController(AttachmentService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Attachment upload(@PathVariable Long applicationId,
                             @RequestParam("file") MultipartFile file) {
        return service.upload(SecurityUtils.currentUser().getId(), applicationId, file);
    }

    @GetMapping
    public List<Attachment> list(@PathVariable Long applicationId) {
        return service.list(applicationId);
    }

    @GetMapping("/{attachmentId}")
    public ResponseEntity<org.springframework.core.io.Resource> download(
            @PathVariable Long applicationId, @PathVariable Long attachmentId) {
        AttachmentDownload d = service.download(applicationId, attachmentId);
        String disposition = "attachment; filename*=UTF-8''" +
                java.net.URLEncoder.encode(d.filename(), StandardCharsets.UTF_8).replace("+", "%20");
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(d.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition)
                .body(d.resource());
    }

    @DeleteMapping("/{attachmentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long applicationId, @PathVariable Long attachmentId) {
        service.delete(SecurityUtils.currentUser().getId(), applicationId, attachmentId);
    }
}
