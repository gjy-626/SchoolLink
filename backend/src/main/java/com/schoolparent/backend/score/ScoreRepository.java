package com.schoolparent.backend.score;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class ScoreRepository {

    private final JdbcTemplate jdbcTemplate;

    public ScoreRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void createExam(Long schoolId, Long classId, String examName, String subjectName, String termLabel, java.time.LocalDate examDate, Long userId) {
        jdbcTemplate.update(
                """
                INSERT INTO exams (school_id, class_id, exam_name, subject_name, term_label, exam_date, status, created_by_user_id, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, 'draft', ?, NOW(), NOW())
                """,
                schoolId, classId, examName, subjectName, termLabel, examDate, userId
        );
    }

    public Long lastId() {
        return jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    public void upsertScore(Long examId, Long studentId, Double scoreValue, String commentText, Long enteredByUserId) {
        jdbcTemplate.update(
                """
                INSERT INTO scores (exam_id, student_id, score_value, comment_text, entered_by_user_id, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, NOW(), NOW())
                ON DUPLICATE KEY UPDATE
                  score_value = VALUES(score_value),
                  comment_text = VALUES(comment_text),
                  entered_by_user_id = VALUES(entered_by_user_id),
                  updated_at = NOW()
                """,
                examId, studentId, scoreValue, commentText, enteredByUserId
        );
    }

    public int updateScoreWithRevision(Long scoreId, Double newScoreValue, String newComment, String reason, Long reviewerUserId) {
        return jdbcTemplate.update(
                """
                UPDATE scores
                SET score_value = ?, comment_text = ?, revision_reason = ?, revision_count = revision_count + 1,
                    reviewed_by_user_id = ?, updated_at = NOW()
                WHERE id = ?
                """,
                newScoreValue, newComment, reason, reviewerUserId, scoreId
        );
    }

    public int publishExam(Long examId, Long reviewerId) {
        return jdbcTemplate.update(
                """
                UPDATE exams
                SET status = 'published', updated_at = NOW()
                WHERE id = ?
                """,
                examId
        );
    }

    public int markExamReviewing(Long examId) {
        return jdbcTemplate.update("UPDATE exams SET status = 'reviewing', updated_at = NOW() WHERE id = ?", examId);
    }

    public int markScoresPublishedByExam(Long examId, Long reviewerId) {
        return jdbcTemplate.update(
                "UPDATE scores SET published_at = NOW(), reviewed_by_user_id = ?, updated_at = NOW() WHERE exam_id = ?",
                reviewerId,
                examId
        );
    }

    public List<Map<String, Object>> listScoresForParent(Long parentUserId, Long examId, Long studentId) {
        return jdbcTemplate.queryForList(
                """
                SELECT sc.id, sc.student_id, s.student_name, ex.id AS exam_id, ex.exam_name, ex.subject_name, ex.term_label, ex.exam_date,
                       sc.score_value, sc.comment_text, sc.published_at, sc.revision_reason, sc.revision_count
                FROM scores sc
                JOIN exams ex ON ex.id = sc.exam_id
                JOIN students s ON s.id = sc.student_id
                JOIN student_guardians sg ON sg.student_id = sc.student_id
                WHERE sg.guardian_user_id = ?
                  AND sg.verified_status = 'approved'
                  AND ex.status = 'published'
                  AND (? IS NULL OR ex.id = ?)
                  AND (? IS NULL OR sc.student_id = ?)
                ORDER BY ex.exam_date DESC, sc.id DESC
                LIMIT 300
                """,
                parentUserId, examId, examId, studentId, studentId
        );
    }

    public List<Map<String, Object>> listScoresForStaff(Long schoolId, Long examId, Long studentId) {
        return jdbcTemplate.queryForList(
                """
                SELECT sc.id, sc.student_id, s.student_name, ex.id AS exam_id, ex.exam_name, ex.subject_name, ex.term_label, ex.exam_date,
                       ex.status AS exam_status, sc.score_value, sc.comment_text, sc.published_at, sc.revision_reason, sc.revision_count
                FROM scores sc
                JOIN exams ex ON ex.id = sc.exam_id
                JOIN students s ON s.id = sc.student_id
                WHERE ex.school_id = ?
                  AND (? IS NULL OR ex.id = ?)
                  AND (? IS NULL OR sc.student_id = ?)
                ORDER BY ex.exam_date DESC, sc.id DESC
                LIMIT 500
                """,
                schoolId, examId, examId, studentId, studentId
        );
    }

    public void insertAccessLog(Long schoolId, Long scoreId, Long viewerUserId, String actionType, String watermarkText, String ip, String ua) {
        jdbcTemplate.update(
                """
                INSERT INTO score_access_logs
                (school_id, score_id, viewer_user_id, action_type, watermark_text, ip_address, user_agent, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, NOW())
                """,
                schoolId, scoreId, viewerUserId, actionType, watermarkText, ip, ua
        );
    }

    public Integer countScoreVisibleToParent(Long scoreId, Long parentUserId) {
        return jdbcTemplate.queryForObject(
                """
                SELECT COUNT(1)
                FROM scores sc
                JOIN student_guardians sg ON sg.student_id = sc.student_id
                JOIN exams ex ON ex.id = sc.exam_id
                WHERE sc.id = ? AND sg.guardian_user_id = ? AND sg.verified_status = 'approved' AND ex.status = 'published'
                """,
                Integer.class,
                scoreId,
                parentUserId
        );
    }
}
