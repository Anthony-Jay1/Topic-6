package com.example.studentevaluation.attachment;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Data-access object for {@code application_attachments}. */
@Repository
public class AttachmentRepository {

    private final JdbcTemplate jdbc;
    private final SimpleJdbcInsert insert;

    private static final String SELECT =
            "SELECT id, application_id, original_filename, storage_path, content_type, file_size, uploaded_at " +
                    "FROM application_attachments ";

    private static final RowMapper<Attachment> MAPPER = (rs, rowNum) -> new Attachment(
            rs.getLong("id"),
            rs.getLong("application_id"),
            rs.getString("original_filename"),
            rs.getString("storage_path"),
            rs.getString("content_type"),
            rs.getLong("file_size"),
            rs.getObject("uploaded_at", LocalDateTime.class));

    public AttachmentRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        this.insert = new SimpleJdbcInsert(jdbc)
                .withTableName("application_attachments")
                .usingColumns("application_id", "original_filename", "storage_path", "content_type", "file_size")
                .usingGeneratedKeyColumns("id");
    }

    public Attachment insert(Long applicationId, String originalFilename, String storagePath,
                             String contentType, long fileSize) {
        Map<String, Object> params = new HashMap<>();
        params.put("application_id", applicationId);
        params.put("original_filename", originalFilename);
        params.put("storage_path", storagePath);
        params.put("content_type", contentType);
        params.put("file_size", fileSize);
        long id = insert.executeAndReturnKey(params).longValue();
        return findById(id).orElseThrow();
    }

    public Optional<Attachment> findById(Long id) {
        return jdbc.query(SELECT + "WHERE id = ?", MAPPER, id).stream().findFirst();
    }

    public List<Attachment> findByApplication(Long applicationId) {
        return jdbc.query(SELECT + "WHERE application_id = ? ORDER BY uploaded_at, id", MAPPER, applicationId);
    }

    public int delete(Long id) {
        return jdbc.update("DELETE FROM application_attachments WHERE id = ?", id);
    }
}
