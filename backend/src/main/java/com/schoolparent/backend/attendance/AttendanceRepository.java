package com.schoolparent.backend.attendance;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Repository
public class AttendanceRepository {

    private final JdbcTemplate jdbcTemplate;

    public AttendanceRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void upsert(Long schoolId, Long classId, Long studentId, LocalDate date, String status, String remark, Long recorderId) {
        jdbcTemplate.update(
                """
                INSERT INTO attendance_records
                (school_id, class_id, student_id, attendance_date, attendance_status, remark, recorded_by_user_id, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, NOW(), NOW())
                ON DUPLICATE KEY UPDATE
                  corrected_from = attendance_status,
                  attendance_status = VALUES(attendance_status),
                  remark = VALUES(remark),
                  recorded_by_user_id = VALUES(recorded_by_user_id),
                  updated_at = NOW()
                """,
                schoolId, classId, studentId, date, status, remark, recorderId
        );
    }

    public int correct(Long id, String status, String reason, Long recorderId) {
        return jdbcTemplate.update(
                """
                UPDATE attendance_records
                SET corrected_from = attendance_status,
                    attendance_status = ?,
                    corrected_reason = ?,
                    recorded_by_user_id = ?,
                    updated_at = NOW()
                WHERE id = ?
                """,
                status, reason, recorderId, id
        );
    }

    public List<Map<String, Object>> listForParent(Long parentUserId, LocalDate from, LocalDate to, Long studentId) {
        return jdbcTemplate.queryForList(
                """
                SELECT ar.id, ar.student_id, s.student_name, ar.class_id, c.class_name, ar.attendance_date, ar.attendance_status, ar.remark,
                       ar.corrected_from, ar.corrected_reason, ar.updated_at
                FROM attendance_records ar
                JOIN students s ON s.id = ar.student_id
                JOIN classes c ON c.id = ar.class_id
                JOIN student_guardians sg ON sg.student_id = ar.student_id
                WHERE sg.guardian_user_id = ? AND sg.verified_status = 'approved'
                  AND (? IS NULL OR ar.attendance_date >= ?)
                  AND (? IS NULL OR ar.attendance_date <= ?)
                  AND (? IS NULL OR ar.student_id = ?)
                ORDER BY ar.attendance_date DESC, ar.id DESC
                LIMIT 300
                """,
                parentUserId, from, from, to, to, studentId, studentId
        );
    }

    public List<Map<String, Object>> listForStaff(Long schoolId, LocalDate from, LocalDate to, Long classId, Long studentId) {
        return jdbcTemplate.queryForList(
                """
                SELECT ar.id, ar.student_id, s.student_name, ar.class_id, c.class_name, ar.attendance_date, ar.attendance_status, ar.remark,
                       ar.corrected_from, ar.corrected_reason, ar.updated_at
                FROM attendance_records ar
                JOIN students s ON s.id = ar.student_id
                JOIN classes c ON c.id = ar.class_id
                WHERE ar.school_id = ?
                  AND (? IS NULL OR ar.attendance_date >= ?)
                  AND (? IS NULL OR ar.attendance_date <= ?)
                  AND (? IS NULL OR ar.class_id = ?)
                  AND (? IS NULL OR ar.student_id = ?)
                ORDER BY ar.attendance_date DESC, ar.id DESC
                LIMIT 500
                """,
                schoolId, from, from, to, to, classId, classId, studentId, studentId
        );
    }
}
