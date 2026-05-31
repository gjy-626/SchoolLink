package com.schoolparent.backend.message;

import com.schoolparent.backend.auth.AuthController;
import com.schoolparent.backend.auth.UserPrincipal;
import com.schoolparent.backend.audit.OperationLogService;
import com.schoolparent.backend.common.ApiResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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

import java.time.LocalTime;
import java.util.List;
import java.util.Map;

@Validated
@RestController
@RequestMapping("/api/messages")
public class MessageController {

    private final JdbcTemplate jdbcTemplate;
    private final OperationLogService operationLogService;

    public MessageController(JdbcTemplate jdbcTemplate, OperationLogService operationLogService) {
        this.jdbcTemplate = jdbcTemplate;
        this.operationLogService = operationLogService;
    }

    @GetMapping("/conversations")
    public ApiResponse<List<Map<String, Object>>> listConversations() {
        UserPrincipal user = AuthController.currentUser();
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                """
                SELECT c.id, c.student_id, s.student_name, c.parent_user_id, pu.real_name AS parent_name,
                       c.teacher_user_id, tu.real_name AS teacher_name, c.status, c.last_message_at,
                       COALESCE(SUM(CASE WHEN mr.receiver_user_id = ? AND mr.read_at IS NULL THEN 1 ELSE 0 END), 0) AS unread_count
                FROM message_conversations c
                JOIN students s ON s.id = c.student_id
                JOIN users pu ON pu.id = c.parent_user_id
                JOIN users tu ON tu.id = c.teacher_user_id
                LEFT JOIN message_records mr ON mr.conversation_id = c.id
                WHERE (c.parent_user_id = ? OR c.teacher_user_id = ?)
                GROUP BY c.id, c.student_id, s.student_name, c.parent_user_id, pu.real_name, c.teacher_user_id, tu.real_name, c.status, c.last_message_at
                ORDER BY c.last_message_at DESC, c.id DESC
                """,
                user.userId(),
                user.userId(),
                user.userId()
        );
        return ApiResponse.ok(rows);
    }

    /**
     * Get available contacts for starting new conversations.
     * Teacher: returns parents with their students (same school, same classes/students they teach).
     * Parent: returns teachers linked to their children.
     */
    @GetMapping("/contacts")
    public ApiResponse<List<Map<String, Object>>> listContacts() {
        UserPrincipal user = AuthController.currentUser();
        List<Map<String, Object>> rows;
        if ("parent".equals(user.roleCode())) {
            rows = jdbcTemplate.queryForList(
                    """
                    SELECT s.id AS student_id, s.student_name, ht.id AS teacher_user_id, ht.real_name AS teacher_name,
                           c.id AS class_id, c.class_name, '班主任' AS subject_name
                    FROM student_guardians sg
                    JOIN students s ON s.id = sg.student_id
                    JOIN classes c ON c.id = s.class_id
                    JOIN users ht ON ht.id = c.homeroom_teacher_id
                    WHERE sg.guardian_user_id = ? AND sg.verified_status = 'approved'
                      AND s.status = 'active' AND c.homeroom_teacher_id IS NOT NULL

                    UNION

                    SELECT s.id AS student_id, s.student_name, tu.id AS teacher_user_id, tu.real_name AS teacher_name,
                           c.id AS class_id, c.class_name, tcs.subject_name
                    FROM student_guardians sg
                    JOIN students s ON s.id = sg.student_id
                    JOIN classes c ON c.id = s.class_id
                    JOIN teacher_class_subjects tcs ON tcs.class_id = c.id
                    JOIN users tu ON tu.id = tcs.teacher_user_id
                    WHERE sg.guardian_user_id = ? AND sg.verified_status = 'approved'
                      AND s.status = 'active'

                    ORDER BY student_name, teacher_name
                    """,
                    user.userId(),
                    user.userId()
            );
        } else {
            rows = jdbcTemplate.queryForList(
                    """
                    SELECT u.id AS user_id, u.real_name, s.id AS student_id, s.student_name,
                           c.id AS class_id, c.class_name
                    FROM users u
                    JOIN user_roles ur ON ur.user_id = u.id
                    JOIN roles r ON r.id = ur.role_id
                    JOIN student_guardians sg ON sg.guardian_user_id = u.id
                    JOIN students s ON s.id = sg.student_id
                    JOIN classes c ON c.id = s.class_id
                    WHERE r.role_code = 'parent'
                      AND u.school_id = ?
                      AND s.school_id = ?
                      AND sg.verified_status = 'approved'
                      AND s.status = 'active'
                    ORDER BY u.real_name, s.student_name
                    """,
                    user.schoolId(),
                    user.schoolId()
            );
        }
        return ApiResponse.ok(rows);
    }

    @PostMapping("/conversations")
    public ApiResponse<Map<String, Object>> createConversation(@RequestBody @Validated CreateConversationRequest request) {
        UserPrincipal user = AuthController.currentUser();
        Long parentUserId = request.parentUserId();
        Long teacherUserId = request.teacherUserId();
        if ("parent".equals(user.roleCode())) {
            parentUserId = user.userId();
        }
        Integer relationValid = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(1)
                FROM student_guardians sg
                WHERE sg.student_id = ?
                  AND sg.guardian_user_id = ?
                  AND sg.verified_status = 'approved'
                """,
                Integer.class,
                request.studentId(),
                parentUserId
        );
        if (relationValid == null || relationValid == 0) {
            throw new IllegalArgumentException("家长与学生监护关系不匹配");
        }
        jdbcTemplate.update(
                """
                INSERT INTO message_conversations (school_id, student_id, parent_user_id, teacher_user_id, status, last_message_at, created_at, updated_at)
                VALUES (?, ?, ?, ?, 'active', NOW(), NOW(), NOW())
                ON DUPLICATE KEY UPDATE status = 'active', updated_at = NOW()
                """,
                user.schoolId(),
                request.studentId(),
                parentUserId,
                teacherUserId
        );
        Long conversationId = jdbcTemplate.queryForObject(
                """
                SELECT id FROM message_conversations
                WHERE student_id = ? AND parent_user_id = ? AND teacher_user_id = ?
                LIMIT 1
                """,
                Long.class,
                request.studentId(),
                parentUserId,
                teacherUserId
        );
        return ApiResponse.ok(Map.of("conversationId", conversationId));
    }

    @GetMapping("/conversations/{conversationId}/records")
    public ApiResponse<List<Map<String, Object>>> listRecords(@PathVariable Long conversationId) {
        UserPrincipal user = AuthController.currentUser();
        verifyParticipant(conversationId, user.userId());
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                """
                SELECT mr.id, mr.sender_user_id, su.real_name AS sender_name, mr.receiver_user_id,
                       mr.message_type, mr.message_content, mr.is_urgent, mr.sent_at, mr.read_at, mr.delivery_status
                FROM message_records mr
                JOIN users su ON su.id = mr.sender_user_id
                WHERE mr.conversation_id = ?
                ORDER BY mr.sent_at ASC, mr.id ASC
                LIMIT 500
                """,
                conversationId
        );
        return ApiResponse.ok(rows);
    }

    @PostMapping("/conversations/{conversationId}/records")
    public ApiResponse<Map<String, Object>> sendMessage(
            @PathVariable Long conversationId,
            @RequestBody @Validated SendMessageRequest request
    ) {
        UserPrincipal user = AuthController.currentUser();
        verifyParticipant(conversationId, user.userId());

        Map<String, Object> conv = jdbcTemplate.queryForMap(
                "SELECT parent_user_id, teacher_user_id FROM message_conversations WHERE id = ?",
                conversationId
        );
        Long parentUserId = ((Number) conv.get("parent_user_id")).longValue();
        Long teacherUserId = ((Number) conv.get("teacher_user_id")).longValue();
        Long receiver = user.userId().equals(parentUserId) ? teacherUserId : parentUserId;

        boolean delayedByQuietHours = false;
        if (receiver.equals(teacherUserId) && !request.isUrgent()) {
            delayedByQuietHours = isTeacherInQuietHours(teacherUserId);
        }

        jdbcTemplate.update(
                """
                INSERT INTO message_records
                (conversation_id, sender_user_id, receiver_user_id, message_type, message_content, is_urgent, sent_at, delivery_status)
                VALUES (?, ?, ?, ?, ?, ?, NOW(), ?)
                """,
                conversationId,
                user.userId(),
                receiver,
                request.messageType(),
                request.messageContent(),
                request.isUrgent() ? 1 : 0,
                delayedByQuietHours ? "sent" : "delivered"
        );
        jdbcTemplate.update(
                "UPDATE message_conversations SET last_message_at = NOW(), updated_at = NOW() WHERE id = ?",
                conversationId
        );
        operationLogService.log(user, "message", "send", "conversation", conversationId, "success", "{\"urgent\":" + request.isUrgent() + "}", null);
        return ApiResponse.ok(Map.of(
                "delayedByQuietHours", delayedByQuietHours,
                "tip", delayedByQuietHours ? "接收教师处于免打扰时段，消息将延迟提醒" : "消息已发送"
        ));
    }

    @PostMapping("/conversations/{conversationId}/read")
    public ApiResponse<Void> markRead(@PathVariable Long conversationId) {
        UserPrincipal user = AuthController.currentUser();
        verifyParticipant(conversationId, user.userId());
        jdbcTemplate.update(
                """
                UPDATE message_records
                SET read_at = NOW(), delivery_status = 'delivered'
                WHERE conversation_id = ? AND receiver_user_id = ? AND read_at IS NULL
                """,
                conversationId,
                user.userId()
        );
        return ApiResponse.ok("已读状态已更新", null);
    }

    @GetMapping("/quiet-hours")
    public ApiResponse<List<Map<String, Object>>> quietHours(@RequestParam(required = false) Long teacherUserId) {
        UserPrincipal user = AuthController.currentUser();
        Long targetTeacherId = teacherUserId;
        if (targetTeacherId == null) {
            targetTeacherId = user.userId();
        }
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                """
                SELECT id, teacher_user_id, weekday, start_time, end_time, enabled
                FROM teacher_quiet_hours
                WHERE teacher_user_id = ?
                ORDER BY weekday ASC
                """,
                targetTeacherId
        );
        return ApiResponse.ok(rows);
    }

    @PostMapping("/quiet-hours")
    public ApiResponse<Void> saveQuietHours(@RequestBody @Validated QuietHoursRequest request) {
        UserPrincipal user = AuthController.currentUser();
        if ("parent".equals(user.roleCode())) {
            throw new IllegalArgumentException("家长不能设置教师免打扰时段");
        }
        Long teacherUserId = request.teacherUserId() == null ? user.userId() : request.teacherUserId();
        jdbcTemplate.update(
                """
                INSERT INTO teacher_quiet_hours
                (teacher_user_id, weekday, start_time, end_time, enabled, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, NOW(), NOW())
                ON DUPLICATE KEY UPDATE
                  start_time = VALUES(start_time),
                  end_time = VALUES(end_time),
                  enabled = VALUES(enabled),
                  updated_at = NOW()
                """,
                teacherUserId,
                request.weekday(),
                request.startTime(),
                request.endTime(),
                request.enabled() ? 1 : 0
        );
        return ApiResponse.ok("免打扰时段已保存", null);
    }

    private void verifyParticipant(Long conversationId, Long userId) {
        Integer count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(1)
                FROM message_conversations
                WHERE id = ? AND (parent_user_id = ? OR teacher_user_id = ?)
                """,
                Integer.class,
                conversationId,
                userId,
                userId
        );
        if (count == null || count == 0) {
            throw new IllegalArgumentException("无权访问该会话");
        }
    }

    private boolean isTeacherInQuietHours(Long teacherUserId) {
        int weekday = java.time.LocalDate.now().getDayOfWeek().getValue();
        List<Map<String, Object>> ranges = jdbcTemplate.queryForList(
                """
                SELECT start_time, end_time, enabled
                FROM teacher_quiet_hours
                WHERE teacher_user_id = ? AND weekday = ? AND enabled = 1
                """,
                teacherUserId,
                weekday
        );
        if (ranges.isEmpty()) {
            return false;
        }
        LocalTime now = LocalTime.now();
        for (Map<String, Object> range : ranges) {
            LocalTime start = ((java.sql.Time) range.get("start_time")).toLocalTime();
            LocalTime end = ((java.sql.Time) range.get("end_time")).toLocalTime();
            if (!now.isBefore(start) && !now.isAfter(end)) {
                return true;
            }
        }
        return false;
    }

    public record CreateConversationRequest(
            @NotNull Long studentId,
            Long parentUserId,
            @NotNull Long teacherUserId
    ) {
    }

    public record SendMessageRequest(
            @NotBlank String messageType,
            @NotBlank String messageContent,
            @NotNull Boolean isUrgent
    ) {
    }

    public record QuietHoursRequest(
            Long teacherUserId,
            @NotNull @Min(1) @Max(7) Integer weekday,
            @NotBlank String startTime,
            @NotBlank String endTime,
            @NotNull Boolean enabled
    ) {
    }
}
