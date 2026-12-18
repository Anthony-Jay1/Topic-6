package com.example.studentevaluation.attachment;

import com.example.studentevaluation.application.ApplicationRepository;
import com.example.studentevaluation.application.BonusApplication;
import com.example.studentevaluation.exception.BadRequestException;
import com.example.studentevaluation.exception.NotFoundException;
import com.example.studentevaluation.org.AssignmentRepository;
import com.example.studentevaluation.org.ClassInfo;
import com.example.studentevaluation.org.StudentProfileRepository;
import com.example.studentevaluation.security.AppUserDetails;
import com.example.studentevaluation.security.SecurityUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Safe file-upload and download for application evidence.
 *
 * <p>Safety measures: a strict content-type allowlist, an explicit size limit,
 * and a server-generated UUID storage name so the client can never influence the
 * on-disk path (path-traversal protection). Downloads resolve a server-stored
 * relative path and re-verify it stays inside the upload root.</p>
 */
@Service
public class AttachmentService {

    private static final long MAX_SIZE_BYTES = 5L * 1024 * 1024; // 5 MB
    private static final Map<String, String> ALLOWED_TYPES = Map.of(
            "application/pdf", ".pdf",
            "image/jpeg", ".jpg",
            "image/png", ".png",
            "application/msword", ".doc",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document", ".docx",
            "application/vnd.ms-excel", ".xls",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", ".xlsx");
    private static final Set<String> FINAL_STATUSES = Set.of("APPROVED", "REJECTED");

    private final AttachmentRepository attachmentRepo;
    private final ApplicationRepository appRepo;
    private final AssignmentRepository assignmentRepo;
    private final StudentProfileRepository profileRepo;
    private final Path attachmentsRoot;

    public AttachmentService(AttachmentRepository attachmentRepo, ApplicationRepository appRepo,
                             AssignmentRepository assignmentRepo, StudentProfileRepository profileRepo,
                             @Value("${app.storage.upload-dir}") String uploadDir) {
        this.attachmentRepo = attachmentRepo;
        this.appRepo = appRepo;
        this.assignmentRepo = assignmentRepo;
        this.profileRepo = profileRepo;
        this.attachmentsRoot = Paths.get(uploadDir).toAbsolutePath().normalize().resolve("attachments");
    }

    @Transactional
    public Attachment upload(Long userId, Long applicationId, MultipartFile file) {
        BonusApplication app = appRepo.findById(applicationId)
                .orElseThrow(() -> new NotFoundException("Application not found: " + applicationId));
        if (!app.studentId().equals(userId)) {
            throw new AccessDeniedException("You can only attach files to your own applications.");
        }
        if (FINAL_STATUSES.contains(app.status())) {
            throw new BadRequestException("Attachments cannot be added to a finalized application.");
        }
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("File is empty.");
        }
        if (file.getSize() > MAX_SIZE_BYTES) {
            throw new BadRequestException("File exceeds the 5 MB limit.");
        }
        String contentType = file.getContentType() == null
                ? "application/octet-stream"
                : file.getContentType().toLowerCase(Locale.ROOT);
        String extension = ALLOWED_TYPES.get(contentType);
        if (extension == null) {
            throw new BadRequestException("Unsupported file type: " + contentType);
        }

        String storedName = UUID.randomUUID() + extension;
        String storagePath = "attachments/" + storedName;
        try {
            Files.createDirectories(attachmentsRoot);
            Path target = attachmentsRoot.resolve(storedName).normalize();
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new RuntimeException("Failed to store file", e);
        }
        return attachmentRepo.insert(applicationId, file.getOriginalFilename(), storagePath,
                contentType, file.getSize());
    }

    public List<Attachment> list(Long applicationId) {
        requireViewer(applicationId);
        return attachmentRepo.findByApplication(applicationId);
    }

    public AttachmentDownload download(Long applicationId, Long attachmentId) {
        requireViewer(applicationId);
        Attachment attachment = attachmentRepo.findById(attachmentId)
                .filter(a -> a.applicationId().equals(applicationId))
                .orElseThrow(() -> new NotFoundException("Attachment not found: " + attachmentId));

        Path root = attachmentsRoot.toAbsolutePath().normalize();
        Path file = root.resolveSibling(attachment.storagePath()).normalize();
        if (!file.startsWith(root)) {
            throw new AccessDeniedException("Invalid attachment path.");
        }
        try {
            Resource resource = new UrlResource(file.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new NotFoundException("Attachment file is missing on disk.");
            }
            return new AttachmentDownload(resource, attachment.originalFilename(), attachment.contentType());
        } catch (MalformedURLException e) {
            throw new RuntimeException("Failed to resolve attachment", e);
        }
    }

    @Transactional
    public void delete(Long userId, Long applicationId, Long attachmentId) {
        BonusApplication app = appRepo.findById(applicationId)
                .orElseThrow(() -> new NotFoundException("Application not found: " + applicationId));
        if (!app.studentId().equals(userId)) {
            throw new AccessDeniedException("You can only delete attachments on your own applications.");
        }
        if (FINAL_STATUSES.contains(app.status())) {
            throw new BadRequestException("Attachments cannot be removed from a finalized application.");
        }
        Attachment attachment = attachmentRepo.findById(attachmentId)
                .filter(a -> a.applicationId().equals(applicationId))
                .orElseThrow(() -> new NotFoundException("Attachment not found: " + attachmentId));
        attachmentRepo.delete(attachmentId);
        Path root = attachmentsRoot.toAbsolutePath().normalize();
        Path file = root.resolveSibling(attachment.storagePath()).normalize();
        if (file.startsWith(root)) {
            try {
                Files.deleteIfExists(file);
            } catch (IOException ignored) {
                // metadata removed; orphan file cleanup is best-effort
            }
        }
    }

    // ---- helpers ----

    private void requireViewer(Long applicationId) {
        var user = SecurityUtils.currentUser();
        var app = appRepo.findById(applicationId)
                .orElseThrow(() -> new NotFoundException("Application not found: " + applicationId));
        boolean allowed = user.getRoles().contains("ADMINISTRATOR")
                || app.studentId().equals(user.getId())
                || isReviewerOfClass(user, app.studentId());
        if (!allowed) {
            throw new AccessDeniedException("You cannot view this application's attachments.");
        }
    }

    private boolean isReviewerOfClass(AppUserDetails user, Long studentId) {
        var profile = profileRepo.findByUserId(studentId).orElse(null);
        if (profile == null) {
            return false;
        }
        Long classId = profile.classId();
        if (user.getRoles().contains("CLASS_REPRESENTATIVE")) {
            return assignmentRepo.findClassByRepresentative(user.getId())
                    .map(ClassInfo::id)
                    .map(classId::equals)
                    .orElse(false);
        }
        if (user.getRoles().contains("ADVISOR")) {
            return assignmentRepo.findClassesByAdvisor(user.getId()).stream()
                    .map(ClassInfo::id)
                    .anyMatch(classId::equals);
        }
        return false;
    }
}
