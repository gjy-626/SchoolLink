package com.schoolparent.backend.pickup;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Repository
public class PickupRepository {

    private final JdbcTemplate jdbcTemplate;

    public PickupRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void saveContact(Long studentId, String name, String mobile, String relationType, boolean authorized, boolean temporary, LocalDateTime validFrom, LocalDateTime validTo) {
        jdbcTemplate.update(
                """
                INSERT INTO pickup_contacts
                (student_id, contact_name, contact_mobile, relation_type, is_authorized, is_temporary, valid_from, valid_to, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW())
                """,
                studentId, name, mobile, relationType, authorized ? 1 : 0, temporary ? 1 : 0, validFrom, validTo
        );
    }

    public List<Map<String, Object>> listContacts(Long studentId) {
        return jdbcTemplate.queryForList(
                """
                SELECT id, student_id, contact_name, contact_mobile, relation_type, is_authorized, is_temporary, valid_from, valid_to, created_at
                FROM pickup_contacts
                WHERE student_id = ?
                ORDER BY id DESC
                """,
                studentId
        );
    }

    public Integer isContactAuthorized(Long contactId) {
        return jdbcTemplate.queryForObject("SELECT is_authorized FROM pickup_contacts WHERE id = ?", Integer.class, contactId);
    }

    public Map<String, Object> getContact(Long contactId) {
        return jdbcTemplate.queryForMap("SELECT valid_from, valid_to, is_temporary FROM pickup_contacts WHERE id = ?", contactId);
    }

    public void saveRecord(Long schoolId, Long studentId, String pickupType, Long operatorId, Long contactId, String verificationResult, String note) {
        jdbcTemplate.update(
                """
                INSERT INTO pickup_records
                (school_id, student_id, pickup_type, event_time, operator_user_id, pickup_contact_id, verification_result, note, created_at)
                VALUES (?, ?, ?, NOW(), ?, ?, ?, ?, NOW())
                """,
                schoolId, studentId, pickupType, operatorId, contactId, verificationResult, note
        );
    }

    public List<Map<String, Object>> listRecordsForParent(Long parentUserId, Long studentId) {
        return jdbcTemplate.queryForList(
                """
                SELECT pr.id, pr.student_id, s.student_name, pr.pickup_type, pr.event_time, pr.verification_result, pr.note,
                       pc.contact_name, pc.contact_mobile
                FROM pickup_records pr
                JOIN students s ON s.id = pr.student_id
                JOIN student_guardians sg ON sg.student_id = pr.student_id
                LEFT JOIN pickup_contacts pc ON pc.id = pr.pickup_contact_id
                WHERE sg.guardian_user_id = ? AND sg.verified_status = 'approved'
                  AND (? IS NULL OR pr.student_id = ?)
                ORDER BY pr.event_time DESC
                LIMIT 300
                """,
                parentUserId, studentId, studentId
        );
    }

    public List<Map<String, Object>> listRecordsForStaff(Long schoolId, Long studentId) {
        return jdbcTemplate.queryForList(
                """
                SELECT pr.id, pr.student_id, s.student_name, pr.pickup_type, pr.event_time, pr.verification_result, pr.note,
                       pc.contact_name, pc.contact_mobile
                FROM pickup_records pr
                JOIN students s ON s.id = pr.student_id
                LEFT JOIN pickup_contacts pc ON pc.id = pr.pickup_contact_id
                WHERE pr.school_id = ?
                  AND (? IS NULL OR pr.student_id = ?)
                ORDER BY pr.event_time DESC
                LIMIT 500
                """,
                schoolId, studentId, studentId
        );
    }
}
