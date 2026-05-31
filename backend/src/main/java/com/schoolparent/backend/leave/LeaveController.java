package com.schoolparent.backend.leave;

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
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/leaves")
public class LeaveController {

    private final JdbcTemplate jdbcTemplate;
    private final OperationLogService operationLogService;

    public LeaveController(JdbcTemplate jdbcTemplate, OperationLogService operationLogService) {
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
                    SELECT lr.id, s.student_name, lr.leave_reason, lr.start_time, lr.end_time,
                           lr.approve_status, lr.approve_comment, lr.created_at
                    FROM leave_requests lr
                    JOIN students s ON s.id = lr.student_id
                    WHERE lr.parent_user_id = ?
                    ORDER BY lr.id DESC
                    LIMIT 100
                    """,
                    user.userId()
            );
        } else {
            rows = jdbcTemplate.queryForList(
                    """
                    SELECT lr.id, s.student_name, lr.leave_reason, lr.start_time, lr.end_time,
                           lr.approve_status, u.real_name AS parent_name, lr.created_at
                    FROM leave_requests lr
                    JOIN students s ON s.id = lr.student_id
                    JOIN users u ON u.id = lr.parent_user_id
                    ORDER BY lr.id DESC
                    LIMIT 100
                    """
            );
        }
        return ApiResponse.ok(rows);
    }

    @PostMapping
    public ApiResponse<Void> create(@RequestBody @Validated CreateLeaveRequest request) {
        UserPrincipal user = AuthController.currentUser();
        RoleGuard.requireParent(user);
        if (request.endTime().isBefore(request.startTime())) {
            throw new IllegalArgumentException("结束时间不能早于开始时间");
        }
        String batchNo = request.batchDays() == null || request.batchDays().isEmpty() ? null : "BATCH-" + UUID.randomUUID();
        jdbcTemplate.update(
                """
                INSERT INTO leave_requests
                (school_id, student_id, parent_user_id, leave_type, leave_reason, start_time, end_time, emergency_flag, batch_no, approve_status, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'pending', NOW(), NOW())
                """,
                user.schoolId(),
                request.studentId(),
                user.userId(),
                request.leaveType(),
                request.leaveReason(),
                request.startTime(),
                request.endTime(),
                request.emergencyFlag() ? 1 : 0,
                batchNo
        );
        Long leaveId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        if (request.batchDays() != null && !request.batchDays().isEmpty()) {
            for (String leaveDate : request.batchDays()) {
                jdbcTemplate.update(
                        """
                        INSERT INTO leave_request_days (leave_request_id, leave_date, day_status, created_at, updated_at)
                        VALUES (?, ?, 'pending', NOW(), NOW())
                        """,
                        leaveId,
                        leaveDate
                );
            }
        }
        operationLogService.log(user, "leave", "create", "leave_request", leaveId, "success", "{}", null);
        return ApiResponse.ok("申请成功", null);
    }

    @PostMapping("/{leaveId}/approve")
    public ApiResponse<Void> approve(@PathVariable Long leaveId, @RequestBody @Validated ApproveRequest request) {
        UserPrincipal user = AuthController.currentUser();
        RoleGuard.requireTeacherOrAdmin(user);
        jdbcTemplate.update(
                """
                UPDATE leave_requests
                SET approve_status = ?, approve_comment = ?, approved_by_user_id = ?, approved_at = NOW(), updated_at = NOW()
                WHERE id = ?
                """,
                request.status(),
                request.comment(),
                user.userId(),
                leaveId
        );
        if ("approved".equals(request.status())) {
            jdbcTemplate.update(
                    """
                    UPDATE attendance_records
                    SET attendance_status = 'absent', remark = CONCAT(COALESCE(remark,''), '[请假审批通过]'), updated_at = NOW()
                    WHERE student_id = (SELECT student_id FROM leave_requests WHERE id = ?)
                      AND attendance_date BETWEEN DATE((SELECT start_time FROM leave_requests WHERE id = ?))
                                             AND DATE((SELECT end_time FROM leave_requests WHERE id = ?))
                    """,
                    leaveId,
                    leaveId,
                    leaveId
            );
            jdbcTemplate.update(
                    "UPDATE leave_request_days SET day_status = 'approved', updated_at = NOW() WHERE leave_request_id = ?",
                    leaveId
            );
        } else if ("rejected".equals(request.status())) {
            jdbcTemplate.update(
                    "UPDATE leave_request_days SET day_status = 'rejected', reject_reason = ?, updated_at = NOW() WHERE leave_request_id = ?",
                    request.comment(),
                    leaveId
            );
        }
        operationLogService.log(user, "leave", "approve", "leave_request", leaveId, "success", "{\"status\":\"" + request.status() + "\"}", null);
        return ApiResponse.ok("审批完成", null);
    }

    @PostMapping("/{leaveId}/resubmit")
    public ApiResponse<Void> resubmit(@PathVariable Long leaveId, @RequestBody @Validated ResubmitRequest request) {
        UserPrincipal user = AuthController.currentUser();
        RoleGuard.requireParent(user);
        jdbcTemplate.update(
                """
                UPDATE leave_requests
                SET leave_reason = ?, attachment_url = ?, approve_status = 'pending', approve_comment = NULL,
                    approved_by_user_id = NULL, approved_at = NULL, updated_at = NOW()
                WHERE id = ? AND parent_user_id = ?
                """,
                request.leaveReason(),
                request.attachmentUrl(),
                leaveId,
                user.userId()
        );
        jdbcTemplate.update(
                "UPDATE leave_request_days SET day_status = 'pending', reject_reason = NULL, updated_at = NOW() WHERE leave_request_id = ?",
                leaveId
        );
        return ApiResponse.ok("请假已重新提交", null);
    }

    @PostMapping("/{leaveId}/cancel")
    public ApiResponse<Void> cancel(@PathVariable Long leaveId, @RequestBody(required = false) CancelRequest request) {
        UserPrincipal user = AuthController.currentUser();
        if ("parent".equals(user.roleCode())) {
            jdbcTemplate.update(
                    """
                    UPDATE leave_requests
                    SET cancel_status = 'cancelled', cancel_by_user_id = ?, cancel_at = NOW(), cancel_note = ?, actual_return_time = NOW(), updated_at = NOW()
                    WHERE id = ? AND parent_user_id = ?
                    """,
                    user.userId(),
                    request == null ? null : request.cancelNote(),
                    leaveId,
                    user.userId()
            );
        } else {
            RoleGuard.requireTeacherOrAdmin(user);
            jdbcTemplate.update(
                    """
                    UPDATE leave_requests
                    SET cancel_status = 'cancelled', cancel_by_user_id = ?, cancel_at = NOW(), cancel_note = ?, actual_return_time = NOW(), updated_at = NOW()
                    WHERE id = ?
                    """,
                    user.userId(),
                    request == null ? null : request.cancelNote(),
                    leaveId
            );
        }
        jdbcTemplate.update("UPDATE leave_request_days SET day_status = 'cancelled', updated_at = NOW() WHERE leave_request_id = ?", leaveId);
        return ApiResponse.ok("销假完成", null);
    }

    public record CreateLeaveRequest(
            @NotNull Long studentId,
            @NotBlank String leaveType,
            @NotBlank String leaveReason,
            @NotNull LocalDateTime startTime,
            @NotNull LocalDateTime endTime,
            @NotNull Boolean emergencyFlag,
            List<String> batchDays
    ) {
    }

    public record ApproveRequest(
            @NotBlank String status,
            String comment
    ) {
    }

    public record ResubmitRequest(
            @NotBlank String leaveReason,
            String attachmentUrl
    ) {
    }

    public record CancelRequest(
            String cancelNote
    ) {
    }
}
