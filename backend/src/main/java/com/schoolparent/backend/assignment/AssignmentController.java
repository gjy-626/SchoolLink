package com.schoolparent.backend.assignment;

import com.schoolparent.backend.auth.AuthController;
import com.schoolparent.backend.auth.UserPrincipal;
import com.schoolparent.backend.audit.OperationLogService;
import com.schoolparent.backend.common.ApiResponse;
import com.schoolparent.backend.common.RoleGuard;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Validated
@RestController
@RequestMapping("/api/assignments")
public class AssignmentController {

    private final JdbcTemplate jdbcTemplate;
    private final OperationLogService operationLogService;

    public AssignmentController(JdbcTemplate jdbcTemplate, OperationLogService operationLogService) {
        this.jdbcTemplate = jdbcTemplate;
        this.operationLogService = operationLogService;
    }

    @GetMapping
    public ApiResponse<List<Map<String, Object>>> list() {
        UserPrincipal user = AuthController.currentUser();
        List<Map<String, Object>> rows;
        if ("parent".equals(user.roleCode())) {
            rows = jdbcTemplate.queryForList(
                    """
                    SELECT a.id, a.title, a.description, a.due_at, a.subject_name,
                           s.id AS student_id, s.student_name, sub.submit_status, sub.score, sub.teacher_feedback
                    FROM student_guardians sg
                    JOIN students s ON s.id = sg.student_id
                    JOIN assignments a ON a.class_id = s.class_id
                    LEFT JOIN assignment_submissions sub ON sub.assignment_id = a.id AND sub.student_id = s.id
                    WHERE sg.guardian_user_id = ? AND sg.verified_status = 'approved'
                    ORDER BY a.id DESC
                    LIMIT 100
                    """,
                    user.userId()
            );
        } else {
            rows = jdbcTemplate.queryForList(
                    """
                    SELECT a.id, a.title, a.description, a.due_at, a.subject_name, c.class_name,
                           COUNT(sub.id) AS submit_count
                    FROM assignments a
                    JOIN classes c ON c.id = a.class_id
                    LEFT JOIN assignment_submissions sub ON sub.assignment_id = a.id AND sub.submit_status <> 'not_submitted'
                    WHERE a.teacher_user_id = ?
                    GROUP BY a.id, a.title, a.description, a.due_at, a.subject_name, c.class_name
                    ORDER BY a.id DESC
                    LIMIT 100
                    """,
                    user.userId()
            );
        }
        return ApiResponse.ok(rows);
    }

    @PostMapping
    public ApiResponse<Void> create(@RequestBody @Validated CreateAssignmentRequest request) {
        UserPrincipal user = AuthController.currentUser();
        RoleGuard.requireTeacherOrAdmin(user);
        jdbcTemplate.update(
                """
                INSERT INTO assignments (school_id, class_id, subject_name, teacher_user_id, title, description, due_at, allow_late_submit, status, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'published', NOW(), NOW())
                """,
                user.schoolId(),
                request.classId(),
                request.subjectName(),
                user.userId(),
                request.title(),
                request.description(),
                request.dueAt(),
                request.allowLateSubmit() ? 1 : 0
        );
        Long assignmentId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        jdbcTemplate.update(
                """
                INSERT INTO assignment_submissions (assignment_id, student_id, created_at, updated_at)
                SELECT ?, s.id, NOW(), NOW()
                FROM students s
                WHERE s.class_id = ?
                """,
                assignmentId,
                request.classId()
        );
        operationLogService.log(user, "assignment", "create", "assignment", assignmentId, "success", "{}", null);
        return ApiResponse.ok("创建成功", null);
    }

    @PostMapping("/{assignmentId}/submit")
    public ApiResponse<Void> submit(@PathVariable Long assignmentId, @RequestBody @Validated SubmitRequest request) {
        UserPrincipal user = AuthController.currentUser();
        RoleGuard.requireParent(user);
        Integer lateAllowed = jdbcTemplate.queryForObject("SELECT allow_late_submit FROM assignments WHERE id = ?", Integer.class, assignmentId);
        LocalDateTime dueAt = jdbcTemplate.queryForObject("SELECT due_at FROM assignments WHERE id = ?", LocalDateTime.class, assignmentId);
        boolean late = dueAt != null && dueAt.isBefore(LocalDateTime.now());
        if (late && (lateAllowed == null || lateAllowed == 0)) {
            throw new IllegalArgumentException("该作业已截止，不允许逾期提交");
        }
        jdbcTemplate.update(
                """
                UPDATE assignment_submissions
                SET submit_content = ?, submit_at = NOW(), submit_status = ?,
                    submitter_parent_user_id = ?, revision_no = revision_no + 1, updated_at = NOW()
                WHERE assignment_id = ? AND student_id = ?
                """,
                request.submitContent(),
                late ? "late_submitted" : "submitted",
                user.userId(),
                assignmentId,
                request.studentId()
        );
        return ApiResponse.ok("提交成功", null);
    }

    @PostMapping("/{assignmentId}/grade")
    public ApiResponse<Void> grade(@PathVariable Long assignmentId, @RequestBody @Validated GradeRequest request) {
        UserPrincipal user = AuthController.currentUser();
        RoleGuard.requireTeacherOrAdmin(user);
        jdbcTemplate.update(
                """
                UPDATE assignment_submissions
                SET score = ?, teacher_feedback = ?, graded_at = NOW(), graded_by_user_id = ?, updated_at = NOW()
                WHERE assignment_id = ? AND student_id = ?
                """,
                request.score(),
                request.teacherFeedback(),
                user.userId(),
                assignmentId,
                request.studentId()
        );
        operationLogService.log(user, "assignment", "grade", "assignment", assignmentId, "success", "{\"studentId\":" + request.studentId() + "}", null);
        return ApiResponse.ok("批改完成", null);
    }

    @GetMapping("/{assignmentId}/stats")
    public ApiResponse<Map<String, Object>> stats(@PathVariable Long assignmentId) {
        UserPrincipal user = AuthController.currentUser();
        RoleGuard.requireTeacherOrAdmin(user);
        Map<String, Object> stats = jdbcTemplate.queryForMap(
                """
                SELECT
                  COUNT(1) AS totalCount,
                  SUM(CASE WHEN submit_status IN ('submitted','late_submitted') THEN 1 ELSE 0 END) AS submittedCount,
                  SUM(CASE WHEN submit_status = 'late_submitted' THEN 1 ELSE 0 END) AS lateSubmittedCount,
                  SUM(CASE WHEN submit_status = 'not_submitted' THEN 1 ELSE 0 END) AS notSubmittedCount
                FROM assignment_submissions
                WHERE assignment_id = ?
                """,
                assignmentId
        );
        List<Map<String, Object>> pendingStudents = jdbcTemplate.queryForList(
                """
                SELECT s.id, s.student_name
                FROM assignment_submissions sub
                JOIN students s ON s.id = sub.student_id
                WHERE sub.assignment_id = ? AND sub.submit_status = 'not_submitted'
                ORDER BY s.student_name
                """,
                assignmentId
        );
        return ApiResponse.ok(Map.of("summary", stats, "notSubmittedStudents", pendingStudents));
    }

    public record CreateAssignmentRequest(
            @NotNull Long classId,
            @NotBlank String subjectName,
            @NotBlank String title,
            @NotBlank String description,
            @NotNull LocalDateTime dueAt,
            @NotNull Boolean allowLateSubmit
    ) {
    }

    public record SubmitRequest(
            @NotNull Long studentId,
            @NotBlank String submitContent
    ) {
    }

    public record GradeRequest(
            @NotNull Long studentId,
            @NotNull Double score,
            String teacherFeedback
    ) {
    }
}
