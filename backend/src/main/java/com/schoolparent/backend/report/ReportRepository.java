package com.schoolparent.backend.report;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Repository
public class ReportRepository {

    private final JdbcTemplate jdbcTemplate;

    public ReportRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Map<String, Object> overview(Long schoolId, Long classId, LocalDate fromDate, LocalDate toDate) {
        Integer noticeTotal = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(1)
                FROM notices n
                JOIN classes target ON target.id = n.target_ref_id
                WHERE n.school_id = ?
                  AND n.status = 'published'
                  AND n.target_type = 'class'
                  AND (? IS NULL OR DATE(n.published_at) >= ?)
                  AND (? IS NULL OR DATE(n.published_at) <= ?)
                """,
                Integer.class,
                schoolId,
                fromDate,
                fromDate,
                toDate,
                toDate
        );
        Integer noticeConfirmed = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(1)
                FROM notice_recipients nr
                JOIN notices n ON n.id = nr.notice_id
                WHERE n.school_id = ?
                  AND nr.receipt_status = 'confirmed'
                  AND (? IS NULL OR DATE(n.published_at) >= ?)
                  AND (? IS NULL OR DATE(n.published_at) <= ?)
                """,
                Integer.class,
                schoolId,
                fromDate,
                fromDate,
                toDate,
                toDate
        );
        Integer assignmentTotal = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(1)
                FROM assignment_submissions s
                JOIN assignments a ON a.id = s.assignment_id
                WHERE a.school_id = ?
                  AND (? IS NULL OR DATE(a.created_at) >= ?)
                  AND (? IS NULL OR DATE(a.created_at) <= ?)
                """,
                Integer.class,
                schoolId,
                fromDate,
                fromDate,
                toDate,
                toDate
        );
        Integer assignmentSubmitted = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(1)
                FROM assignment_submissions s
                JOIN assignments a ON a.id = s.assignment_id
                WHERE a.school_id = ?
                  AND s.submit_status <> 'not_submitted'
                  AND (? IS NULL OR DATE(a.created_at) >= ?)
                  AND (? IS NULL OR DATE(a.created_at) <= ?)
                """,
                Integer.class,
                schoolId,
                fromDate,
                fromDate,
                toDate,
                toDate
        );
        Integer attendanceTotal = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(1) FROM attendance_records
                WHERE school_id = ?
                  AND (? IS NULL OR attendance_date >= ?)
                  AND (? IS NULL OR attendance_date <= ?)
                """,
                Integer.class,
                schoolId,
                fromDate,
                fromDate,
                toDate,
                toDate
        );
        Integer attendanceAbnormal = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(1) FROM attendance_records
                WHERE school_id = ?
                  AND attendance_status IN ('late','early_leave','absent')
                  AND (? IS NULL OR attendance_date >= ?)
                  AND (? IS NULL OR attendance_date <= ?)
                """,
                Integer.class,
                schoolId,
                fromDate,
                fromDate,
                toDate,
                toDate
        );
        Integer leavePending = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(1) FROM leave_requests
                WHERE school_id = ?
                  AND approve_status = 'pending'
                  AND (? IS NULL OR DATE(created_at) >= ?)
                  AND (? IS NULL OR DATE(created_at) <= ?)
                """,
                Integer.class,
                schoolId,
                fromDate,
                fromDate,
                toDate,
                toDate
        );
        return Map.of(
                "noticeTotal", noticeTotal == null ? 0 : noticeTotal,
                "noticeConfirmed", noticeConfirmed == null ? 0 : noticeConfirmed,
                "assignmentTotal", assignmentTotal == null ? 0 : assignmentTotal,
                "assignmentSubmitted", assignmentSubmitted == null ? 0 : assignmentSubmitted,
                "attendanceTotal", attendanceTotal == null ? 0 : attendanceTotal,
                "attendanceAbnormal", attendanceAbnormal == null ? 0 : attendanceAbnormal,
                "leavePending", leavePending == null ? 0 : leavePending
        );
    }

    public List<Map<String, Object>> leaveTrend(Long schoolId, LocalDate fromDate, LocalDate toDate) {
        return jdbcTemplate.queryForList(
                """
                SELECT DATE(created_at) AS date_key, COUNT(1) AS total_count,
                       SUM(CASE WHEN approve_status = 'approved' THEN 1 ELSE 0 END) AS approved_count,
                       SUM(CASE WHEN approve_status = 'rejected' THEN 1 ELSE 0 END) AS rejected_count
                FROM leave_requests
                WHERE school_id = ?
                  AND (? IS NULL OR DATE(created_at) >= ?)
                  AND (? IS NULL OR DATE(created_at) <= ?)
                GROUP BY DATE(created_at)
                ORDER BY DATE(created_at) DESC
                LIMIT 90
                """,
                schoolId,
                fromDate,
                fromDate,
                toDate,
                toDate
        );
    }
}
