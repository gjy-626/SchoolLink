package com.schoolparent.backend.schedule;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Repository
public class ScheduleRepository {

    private final JdbcTemplate jdbcTemplate;

    public ScheduleRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void upsertSchedule(
            Long schoolId,
            Long classId,
            Integer weekday,
            Integer periodNo,
            String subjectName,
            Long teacherUserId,
            String startTime,
            String endTime
    ) {
        jdbcTemplate.update(
                """
                INSERT INTO class_schedules
                (school_id, class_id, weekday, period_no, subject_name, teacher_user_id, start_time, end_time, schedule_version, status, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, 1, 1, NOW(), NOW())
                ON DUPLICATE KEY UPDATE
                  subject_name = VALUES(subject_name),
                  teacher_user_id = VALUES(teacher_user_id),
                  start_time = VALUES(start_time),
                  end_time = VALUES(end_time),
                  updated_at = NOW()
                """,
                schoolId, classId, weekday, periodNo, subjectName, teacherUserId, startTime, endTime
        );
    }

    public List<Map<String, Object>> listSchedules(Long schoolId, Long classId, Integer weekday) {
        return jdbcTemplate.queryForList(
                """
                SELECT cs.id, cs.class_id, c.class_name, cs.weekday, cs.period_no, cs.subject_name, cs.teacher_user_id, u.real_name AS teacher_name,
                       cs.start_time, cs.end_time, cs.schedule_version, cs.updated_at
                FROM class_schedules cs
                JOIN classes c ON c.id = cs.class_id
                LEFT JOIN users u ON u.id = cs.teacher_user_id
                WHERE cs.school_id = ?
                  AND (? IS NULL OR cs.class_id = ?)
                  AND (? IS NULL OR cs.weekday = ?)
                  AND cs.status = 1
                ORDER BY cs.class_id, cs.weekday, cs.period_no
                LIMIT 500
                """,
                schoolId, classId, classId, weekday, weekday
        );
    }

    public void createAdjustment(
            Long schoolId,
            Long classId,
            Long scheduleId,
            LocalDate adjustedDate,
            Integer originalPeriodNo,
            Integer newPeriodNo,
            String originalSubject,
            String newSubject,
            String reason,
            Long requesterId
    ) {
        jdbcTemplate.update(
                """
                INSERT INTO class_schedule_adjustments
                (school_id, class_id, schedule_id, adjusted_date, original_period_no, new_period_no, original_subject_name, new_subject_name, reason, requested_by_user_id, notify_status, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'sent', NOW(), NOW())
                """,
                schoolId, classId, scheduleId, adjustedDate, originalPeriodNo, newPeriodNo, originalSubject, newSubject, reason, requesterId
        );
    }

    public List<Map<String, Object>> listAdjustments(Long schoolId, Long classId) {
        return jdbcTemplate.queryForList(
                """
                SELECT a.id, a.class_id, c.class_name, a.adjusted_date, a.original_period_no, a.new_period_no, a.original_subject_name,
                       a.new_subject_name, a.reason, a.notify_status, a.created_at
                FROM class_schedule_adjustments a
                JOIN classes c ON c.id = a.class_id
                WHERE a.school_id = ?
                  AND (? IS NULL OR a.class_id = ?)
                ORDER BY a.adjusted_date DESC, a.id DESC
                LIMIT 300
                """,
                schoolId, classId, classId
        );
    }

    public List<Map<String, Object>> parentWeekView(Long parentUserId, Long classId, Integer weekday) {
        return jdbcTemplate.queryForList(
                """
                SELECT cs.id, cs.class_id, c.class_name, cs.weekday, cs.period_no, cs.subject_name, cs.start_time, cs.end_time,
                       COALESCE(adj.reason, '') AS latest_adjust_reason
                FROM class_schedules cs
                JOIN classes c ON c.id = cs.class_id
                LEFT JOIN (
                    SELECT class_id, MAX(id) max_id
                    FROM class_schedule_adjustments
                    GROUP BY class_id
                ) latest ON latest.class_id = cs.class_id
                LEFT JOIN class_schedule_adjustments adj ON adj.id = latest.max_id
                WHERE cs.class_id IN (
                    SELECT DISTINCT s.class_id
                    FROM student_guardians sg
                    JOIN students s ON s.id = sg.student_id
                    WHERE sg.guardian_user_id = ? AND sg.verified_status = 'approved'
                )
                AND (? IS NULL OR cs.class_id = ?)
                AND (? IS NULL OR cs.weekday = ?)
                AND cs.status = 1
                ORDER BY cs.class_id, cs.weekday, cs.period_no
                LIMIT 300
                """,
                parentUserId, classId, classId, weekday, weekday
        );
    }
}
