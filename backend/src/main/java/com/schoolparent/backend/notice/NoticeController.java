package com.schoolparent.backend.notice;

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
@RequestMapping("/api/notices")
public class NoticeController {

    private final JdbcTemplate jdbcTemplate;
    private final OperationLogService operationLogService;

    public NoticeController(JdbcTemplate jdbcTemplate, OperationLogService operationLogService) {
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
                    SELECT n.id, n.title, n.content, n.published_at,
                           nr.read_at, nr.receipt_status
                    FROM notice_recipients nr
                    JOIN notices n ON n.id = nr.notice_id
                    WHERE nr.parent_user_id = ?
                    ORDER BY n.id DESC
                    LIMIT 50
                    """,
                    user.userId()
            );
        } else {
            rows = jdbcTemplate.queryForList(
                    """
                    SELECT n.id, n.title, n.content, n.published_at,
                           COUNT(nr.id) AS recipient_count,
                           SUM(CASE WHEN nr.read_at IS NOT NULL THEN 1 ELSE 0 END) AS read_count
                    FROM notices n
                    LEFT JOIN notice_recipients nr ON nr.notice_id = n.id
                    WHERE n.publisher_user_id = ?
                    GROUP BY n.id, n.title, n.content, n.published_at
                    ORDER BY n.id DESC
                    LIMIT 50
                    """,
                    user.userId()
            );
        }
        return ApiResponse.ok(rows);
    }

    @PostMapping
    public ApiResponse<Void> publish(@RequestBody @Validated PublishNoticeRequest request) {
        UserPrincipal user = AuthController.currentUser();
        RoleGuard.requireTeacherOrAdmin(user);

        jdbcTemplate.update(
                """
                INSERT INTO notices
                (school_id, publisher_user_id, title, content, target_type, target_ref_id, receipt_deadline, status, version_no, published_at, created_at, updated_at)
                VALUES (?, ?, ?, ?, 'class', ?, ?, 'published', 1, ?, ?, ?)
                """,
                user.schoolId(),
                user.userId(),
                request.title(),
                request.content(),
                request.classId(),
                request.receiptDeadline(),
                LocalDateTime.now(),
                LocalDateTime.now(),
                LocalDateTime.now()
        );
        Long noticeId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        jdbcTemplate.update(
                """
                INSERT INTO notice_recipients (notice_id, parent_user_id, student_id, created_at, updated_at)
                SELECT ?, sg.guardian_user_id, s.id, NOW(), NOW()
                FROM students s
                JOIN student_guardians sg ON sg.student_id = s.id
                WHERE s.class_id = ? AND sg.verified_status = 'approved'
                """,
                noticeId,
                request.classId()
        );
        operationLogService.log(user, "notice", "publish", "notice", noticeId, "success", "{}", null);
        return ApiResponse.ok("发布成功", null);
    }

    @PostMapping("/{noticeId}/read")
    public ApiResponse<Void> markRead(@PathVariable @NotNull Long noticeId) {
        UserPrincipal user = AuthController.currentUser();
        RoleGuard.requireParent(user);
        jdbcTemplate.update(
                """
                UPDATE notice_recipients
                SET read_at = NOW(), receipt_status = 'confirmed', updated_at = NOW()
                WHERE notice_id = ? AND parent_user_id = ?
                """,
                noticeId,
                user.userId()
        );
        return ApiResponse.ok("已回执", null);
    }

    @GetMapping("/{noticeId}/receipt-stats")
    public ApiResponse<Map<String, Object>> receiptStats(@PathVariable Long noticeId) {
        UserPrincipal user = AuthController.currentUser();
        RoleGuard.requireTeacherOrAdmin(user);
        Map<String, Object> stats = jdbcTemplate.queryForMap(
                """
                SELECT
                  COUNT(1) AS recipientCount,
                  SUM(CASE WHEN receipt_status = 'confirmed' THEN 1 ELSE 0 END) AS confirmedCount,
                  SUM(CASE WHEN receipt_status = 'pending' THEN 1 ELSE 0 END) AS pendingCount,
                  SUM(CASE WHEN receipt_status = 'overdue' THEN 1 ELSE 0 END) AS overdueCount
                FROM notice_recipients
                WHERE notice_id = ?
                """,
                noticeId
        );
        return ApiResponse.ok(stats);
    }

    @PostMapping("/{noticeId}/remind")
    public ApiResponse<Void> remind(@PathVariable Long noticeId) {
        UserPrincipal user = AuthController.currentUser();
        RoleGuard.requireTeacherOrAdmin(user);
        jdbcTemplate.update(
                """
                UPDATE notice_recipients
                SET reminder_count = reminder_count + 1, last_reminded_at = NOW(), updated_at = NOW()
                WHERE notice_id = ? AND receipt_status <> 'confirmed'
                """,
                noticeId
        );
        operationLogService.log(user, "notice", "remind", "notice", noticeId, "success", "{}", null);
        return ApiResponse.ok("催办已发送", null);
    }

    @PostMapping("/{noticeId}/revoke")
    public ApiResponse<Void> revoke(@PathVariable Long noticeId) {
        UserPrincipal user = AuthController.currentUser();
        RoleGuard.requireTeacherOrAdmin(user);
        jdbcTemplate.update(
                """
                UPDATE notices
                SET status = 'revoked', version_no = version_no + 1, updated_at = NOW()
                WHERE id = ?
                """,
                noticeId
        );
        operationLogService.log(user, "notice", "revoke", "notice", noticeId, "success", "{}", null);
        return ApiResponse.ok("通知已撤回", null);
    }

    public record PublishNoticeRequest(
            @NotBlank String title,
            @NotBlank String content,
            @NotNull Long classId,
            LocalDateTime receiptDeadline
    ) {
    }
}
