package com.schoolparent.backend.safety;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Repository
public class SafetyRepository {

    private final JdbcTemplate jdbcTemplate;

    public SafetyRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void createIncident(Long schoolId, Long classId, Long studentId, String level, String type, String title, String detail, LocalDateTime occurrenceTime, Long reporterId) {
        jdbcTemplate.update(
                """
                INSERT INTO safety_incidents
                (school_id, class_id, student_id, incident_level, incident_type, incident_title, incident_detail, occurrence_time, reporter_user_id, handling_status, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'reported', NOW(), NOW())
                """,
                schoolId, classId, studentId, level, type, title, detail, occurrenceTime, reporterId
        );
    }

    public Long lastId() {
        return jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    public int closeIncident(Long id, String result) {
        return jdbcTemplate.update(
                """
                UPDATE safety_incidents
                SET handling_status = 'closed', handling_result = ?, closed_at = NOW(), updated_at = NOW()
                WHERE id = ?
                """,
                result, id
        );
    }

    public List<Map<String, Object>> listForParent(Long parentUserId, String handlingStatus) {
        return jdbcTemplate.queryForList(
                """
                SELECT si.id, si.class_id, si.student_id, s.student_name, si.incident_level, si.incident_type, si.incident_title,
                       si.incident_detail, si.occurrence_time, si.handling_status, si.handling_result, si.closed_at
                FROM safety_incidents si
                JOIN students s ON s.id = si.student_id
                JOIN student_guardians sg ON sg.student_id = si.student_id
                WHERE sg.guardian_user_id = ? AND sg.verified_status = 'approved'
                  AND (? IS NULL OR si.handling_status = ?)
                ORDER BY si.occurrence_time DESC
                LIMIT 200
                """,
                parentUserId, handlingStatus, handlingStatus
        );
    }

    public List<Map<String, Object>> listForStaff(Long schoolId, String handlingStatus) {
        return jdbcTemplate.queryForList(
                """
                SELECT si.id, si.class_id, si.student_id, s.student_name, si.incident_level, si.incident_type, si.incident_title,
                       si.incident_detail, si.occurrence_time, si.handling_status, si.handling_result, si.closed_at
                FROM safety_incidents si
                LEFT JOIN students s ON s.id = si.student_id
                WHERE si.school_id = ?
                  AND (? IS NULL OR si.handling_status = ?)
                ORDER BY si.occurrence_time DESC
                LIMIT 500
                """,
                schoolId, handlingStatus, handlingStatus
        );
    }

    public void notifyIncident(Long incidentId) {
        jdbcTemplate.update(
                """
                INSERT INTO safety_incident_notices (incident_id, parent_user_id, notify_at, notify_status, created_at)
                SELECT ?, sg.guardian_user_id, NOW(), 'sent', NOW()
                FROM safety_incidents si
                JOIN student_guardians sg ON sg.student_id = si.student_id
                WHERE si.id = ? AND sg.verified_status = 'approved'
                ON DUPLICATE KEY UPDATE notify_at = NOW(), notify_status = 'sent'
                """,
                incidentId, incidentId
        );
    }
}
