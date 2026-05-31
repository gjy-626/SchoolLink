package com.schoolparent.backend.growth;

import com.schoolparent.backend.auth.AuthController;
import com.schoolparent.backend.auth.UserPrincipal;
import com.schoolparent.backend.common.ApiResponse;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Validated
@RestController
@RequestMapping("/api/growth")
public class GrowthController {

    private final JdbcTemplate jdbcTemplate;

    public GrowthController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/records")
    public ApiResponse<List<Map<String, Object>>> listRecords(@RequestParam(required = false) Long studentId) {
        UserPrincipal user = AuthController.currentUser();
        List<Map<String, Object>> rows;
        if ("parent".equals(user.roleCode())) {
            rows = jdbcTemplate.queryForList(
                    """
                    SELECT pr.id, pr.student_id, s.student_name, pr.record_type, pr.record_content, pr.record_date,
                           pr.parent_feedback, pr.feedback_at, pr.dispute_status, pr.resolve_note,
                           u.real_name AS teacher_name
                    FROM performance_records pr
                    JOIN students s ON s.id = pr.student_id
                    JOIN users u ON u.id = pr.teacher_user_id
                    JOIN student_guardians sg ON sg.student_id = pr.student_id
                    WHERE sg.guardian_user_id = ?
                      AND sg.verified_status = 'approved'
                      AND (? IS NULL OR pr.student_id = ?)
                    ORDER BY pr.record_date DESC, pr.id DESC
                    LIMIT 200
                    """,
                    user.userId(),
                    studentId,
                    studentId
            );
        } else {
            rows = jdbcTemplate.queryForList(
                    """
                    SELECT pr.id, pr.student_id, s.student_name, pr.record_type, pr.record_content, pr.record_date,
                           pr.parent_feedback, pr.feedback_at, pr.dispute_status, pr.resolve_note,
                           u.real_name AS teacher_name
                    FROM performance_records pr
                    JOIN students s ON s.id = pr.student_id
                    JOIN users u ON u.id = pr.teacher_user_id
                    WHERE pr.school_id = ?
                      AND (? IS NULL OR pr.student_id = ?)
                    ORDER BY pr.record_date DESC, pr.id DESC
                    LIMIT 200
                    """,
                    user.schoolId(),
                    studentId,
                    studentId
            );
        }
        return ApiResponse.ok(rows);
    }

    @PostMapping("/records")
    public ApiResponse<Void> createRecord(@RequestBody @Validated CreateRecordRequest request) {
        UserPrincipal user = AuthController.currentUser();
        if ("parent".equals(user.roleCode())) {
            throw new IllegalArgumentException("家长不能录入成长记录");
        }
        jdbcTemplate.update(
                """
                INSERT INTO performance_records
                (school_id, class_id, student_id, teacher_user_id, record_type, record_content, record_date, dispute_status, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, 'none', NOW(), NOW())
                """,
                user.schoolId(),
                request.classId(),
                request.studentId(),
                user.userId(),
                request.recordType(),
                request.recordContent(),
                request.recordDate()
        );
        return ApiResponse.ok("成长记录已保存", null);
    }

    @PostMapping("/records/{recordId}/feedback")
    public ApiResponse<Void> feedback(@PathVariable Long recordId, @RequestBody @Validated FeedbackRequest request) {
        UserPrincipal user = AuthController.currentUser();
        if (!"parent".equals(user.roleCode())) {
            throw new IllegalArgumentException("仅家长可提交反馈");
        }
        Integer linked = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(1)
                FROM performance_records pr
                JOIN student_guardians sg ON sg.student_id = pr.student_id
                WHERE pr.id = ? AND sg.guardian_user_id = ? AND sg.verified_status = 'approved'
                """,
                Integer.class,
                recordId,
                user.userId()
        );
        if (linked == null || linked == 0) {
            throw new IllegalArgumentException("无权反馈该成长记录");
        }
        jdbcTemplate.update(
                """
                UPDATE performance_records
                SET parent_feedback = ?, feedback_at = NOW(), dispute_status = ?, updated_at = NOW()
                WHERE id = ?
                """,
                request.parentFeedback(),
                request.disputeStatus(),
                recordId
        );
        return ApiResponse.ok("反馈已提交", null);
    }

    @GetMapping("/reports")
    public ApiResponse<List<Map<String, Object>>> listReports(@RequestParam(required = false) Long studentId) {
        UserPrincipal user = AuthController.currentUser();
        List<Map<String, Object>> rows;
        if ("parent".equals(user.roleCode())) {
            rows = jdbcTemplate.queryForList(
                    """
                    SELECT gr.id, gr.student_id, s.student_name, gr.term_label, gr.report_title, gr.report_content, gr.generated_at
                    FROM growth_reports gr
                    JOIN students s ON s.id = gr.student_id
                    JOIN student_guardians sg ON sg.student_id = gr.student_id
                    WHERE sg.guardian_user_id = ?
                      AND sg.verified_status = 'approved'
                      AND (? IS NULL OR gr.student_id = ?)
                    ORDER BY gr.generated_at DESC
                    LIMIT 100
                    """,
                    user.userId(),
                    studentId,
                    studentId
            );
        } else {
            rows = jdbcTemplate.queryForList(
                    """
                    SELECT gr.id, gr.student_id, s.student_name, gr.term_label, gr.report_title, gr.report_content, gr.generated_at
                    FROM growth_reports gr
                    JOIN students s ON s.id = gr.student_id
                    WHERE gr.school_id = ?
                      AND (? IS NULL OR gr.student_id = ?)
                    ORDER BY gr.generated_at DESC
                    LIMIT 100
                    """,
                    user.schoolId(),
                    studentId,
                    studentId
            );
        }
        return ApiResponse.ok(rows);
    }

    @GetMapping("/reports/export")
    public ApiResponse<Map<String, Object>> exportReport(@RequestParam Long studentId, @RequestParam(required = false) String termLabel) {
        UserPrincipal user = AuthController.currentUser();
        String sql;
        List<Map<String, Object>> rows;
        if ("parent".equals(user.roleCode())) {
            sql = """
                    SELECT gr.id, gr.student_id, s.student_name, gr.term_label, gr.report_title, gr.report_content, gr.generated_at
                    FROM growth_reports gr
                    JOIN students s ON s.id = gr.student_id
                    JOIN student_guardians sg ON sg.student_id = gr.student_id
                    WHERE gr.student_id = ?
                      AND sg.guardian_user_id = ?
                      AND sg.verified_status = 'approved'
                      AND (? IS NULL OR gr.term_label = ?)
                    ORDER BY gr.generated_at DESC
                    """;
            rows = jdbcTemplate.queryForList(sql, studentId, user.userId(), termLabel, termLabel);
        } else {
            sql = """
                    SELECT gr.id, gr.student_id, s.student_name, gr.term_label, gr.report_title, gr.report_content, gr.generated_at
                    FROM growth_reports gr
                    JOIN students s ON s.id = gr.student_id
                    WHERE gr.school_id = ?
                      AND gr.student_id = ?
                      AND (? IS NULL OR gr.term_label = ?)
                    ORDER BY gr.generated_at DESC
                    """;
            rows = jdbcTemplate.queryForList(sql, user.schoolId(), studentId, termLabel, termLabel);
        }
        StringBuilder content = new StringBuilder();
        for (Map<String, Object> row : rows) {
            content.append("【").append(row.get("term_label")).append("】")
                    .append(row.get("report_title")).append("\n")
                    .append(row.get("report_content")).append("\n\n");
        }
        return ApiResponse.ok(Map.of(
                "studentId", studentId,
                "termLabel", termLabel == null ? "all" : termLabel,
                "lineCount", rows.size(),
                "exportText", content.toString().trim()
        ));
    }

    @PostMapping("/reports")
    public ApiResponse<Void> saveReport(@RequestBody @Validated SaveReportRequest request) {
        UserPrincipal user = AuthController.currentUser();
        if ("parent".equals(user.roleCode())) {
            throw new IllegalArgumentException("家长不能生成成长报告");
        }
        jdbcTemplate.update(
                """
                INSERT INTO growth_reports (school_id, student_id, term_label, report_title, report_content, generated_by_user_id, generated_at)
                VALUES (?, ?, ?, ?, ?, ?, NOW())
                ON DUPLICATE KEY UPDATE
                  report_title = VALUES(report_title),
                  report_content = VALUES(report_content),
                  generated_by_user_id = VALUES(generated_by_user_id),
                  generated_at = NOW()
                """,
                user.schoolId(),
                request.studentId(),
                request.termLabel(),
                request.reportTitle(),
                request.reportContent(),
                user.userId()
        );
        return ApiResponse.ok("成长报告已保存", null);
    }

    @GetMapping("/templates")
    public ApiResponse<List<Map<String, Object>>> listTemplates() {
        UserPrincipal user = AuthController.currentUser();
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                """
                SELECT id, template_scope, teacher_user_id, subject_name, scene_type, template_title, template_content, status, created_at
                FROM comment_templates
                WHERE school_id = ?
                  AND status = 1
                  AND (template_scope = 'school_public' OR teacher_user_id = ?)
                ORDER BY template_scope DESC, id DESC
                LIMIT 200
                """,
                user.schoolId(),
                user.userId()
        );
        return ApiResponse.ok(rows);
    }

    @PostMapping("/templates")
    public ApiResponse<Void> createTemplate(@RequestBody @Validated CreateTemplateRequest request) {
        UserPrincipal user = AuthController.currentUser();
        if ("parent".equals(user.roleCode())) {
            throw new IllegalArgumentException("家长不能维护评语模板");
        }
        Long teacherUserId = "school_public".equals(request.templateScope()) ? null : user.userId();
        jdbcTemplate.update(
                """
                INSERT INTO comment_templates
                (school_id, template_scope, teacher_user_id, subject_name, scene_type, template_title, template_content, status, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, 1, NOW(), NOW())
                """,
                user.schoolId(),
                request.templateScope(),
                teacherUserId,
                request.subjectName(),
                request.sceneType(),
                request.templateTitle(),
                request.templateContent()
        );
        return ApiResponse.ok("评语模板已创建", null);
    }

    public record CreateRecordRequest(
            @NotNull Long classId,
            @NotNull Long studentId,
            @NotBlank String recordType,
            @NotBlank String recordContent,
            @NotNull LocalDate recordDate
    ) {
    }

    public record FeedbackRequest(
            @NotBlank String parentFeedback,
            @NotBlank String disputeStatus
    ) {
    }

    public record SaveReportRequest(
            @NotNull Long studentId,
            @NotBlank String termLabel,
            @NotBlank String reportTitle,
            @NotBlank String reportContent
    ) {
    }

    public record CreateTemplateRequest(
            @NotBlank String templateScope,
            String subjectName,
            String sceneType,
            @NotBlank String templateTitle,
            @NotBlank String templateContent
    ) {
    }
}
