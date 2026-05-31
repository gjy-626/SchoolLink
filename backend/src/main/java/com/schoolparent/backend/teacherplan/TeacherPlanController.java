package com.schoolparent.backend.teacherplan;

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
@RequestMapping("/api")
public class TeacherPlanController {

    private final JdbcTemplate jdbcTemplate;

    public TeacherPlanController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/teacher-plans")
    public ApiResponse<List<Map<String, Object>>> listPlans(
            @RequestParam(required = false) Long teacherUserId,
            @RequestParam(required = false) LocalDate weekStartDate
    ) {
        UserPrincipal user = AuthController.currentUser();
        Long targetTeacherId = teacherUserId;
        if ("homeroom_teacher".equals(user.roleCode()) || "subject_teacher".equals(user.roleCode())) {
            targetTeacherId = user.userId();
        }
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                """
                SELECT p.id, p.teacher_user_id, u.real_name AS teacher_name, p.week_start_date, p.week_end_date,
                       p.plan_content, p.submit_status, p.submitted_at, p.reviewer_user_id, ru.real_name AS reviewer_name, p.review_comment,
                       p.created_at, p.updated_at
                FROM teacher_weekly_plans p
                JOIN users u ON u.id = p.teacher_user_id
                LEFT JOIN users ru ON ru.id = p.reviewer_user_id
                WHERE p.school_id = ?
                  AND (? IS NULL OR p.teacher_user_id = ?)
                  AND (? IS NULL OR p.week_start_date = ?)
                ORDER BY p.week_start_date DESC, p.id DESC
                LIMIT 200
                """,
                user.schoolId(),
                targetTeacherId,
                targetTeacherId,
                weekStartDate,
                weekStartDate
        );
        return ApiResponse.ok(rows);
    }

    @PostMapping("/teacher-plans")
    public ApiResponse<Void> savePlan(@RequestBody @Validated SavePlanRequest request) {
        UserPrincipal user = AuthController.currentUser();
        if ("parent".equals(user.roleCode())) {
            throw new IllegalArgumentException("家长不能提交教师周计划");
        }
        Long teacherId = request.teacherUserId() == null ? user.userId() : request.teacherUserId();
        jdbcTemplate.update(
                """
                INSERT INTO teacher_weekly_plans
                (school_id, teacher_user_id, week_start_date, week_end_date, plan_content, submit_status, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, 'draft', NOW(), NOW())
                ON DUPLICATE KEY UPDATE
                  week_end_date = VALUES(week_end_date),
                  plan_content = VALUES(plan_content),
                  updated_at = NOW()
                """,
                user.schoolId(),
                teacherId,
                request.weekStartDate(),
                request.weekEndDate(),
                request.planContent()
        );
        return ApiResponse.ok("周计划已保存为草稿", null);
    }

    @PostMapping("/teacher-plans/{planId}/submit")
    public ApiResponse<Void> submitPlan(@PathVariable Long planId) {
        UserPrincipal user = AuthController.currentUser();
        if ("parent".equals(user.roleCode())) {
            throw new IllegalArgumentException("家长不能提交教师周计划");
        }
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM teacher_weekly_plans WHERE id = ? AND teacher_user_id = ?",
                Integer.class,
                planId,
                user.userId()
        );
        if (count == null || count == 0) {
            throw new IllegalArgumentException("仅计划创建教师可提交");
        }
        jdbcTemplate.update(
                """
                UPDATE teacher_weekly_plans
                SET submit_status = 'submitted', submitted_at = NOW(), updated_at = NOW()
                WHERE id = ?
                """,
                planId
        );
        return ApiResponse.ok("周计划已提交", null);
    }

    @PostMapping("/teacher-plans/{planId}/review")
    public ApiResponse<Void> reviewPlan(@PathVariable Long planId, @RequestBody @Validated ReviewPlanRequest request) {
        UserPrincipal user = AuthController.currentUser();
        if (!"school_admin".equals(user.roleCode())) {
            throw new IllegalArgumentException("仅管理员可审核教师周计划");
        }
        jdbcTemplate.update(
                """
                UPDATE teacher_weekly_plans
                SET reviewer_user_id = ?, review_comment = ?, updated_at = NOW()
                WHERE id = ?
                """,
                user.userId(),
                request.reviewComment(),
                planId
        );
        return ApiResponse.ok("周计划审核意见已保存", null);
    }

    @GetMapping("/duty-schedules")
    public ApiResponse<List<Map<String, Object>>> listDuties(
            @RequestParam(required = false) Long classId,
            @RequestParam(required = false) LocalDate startDate,
            @RequestParam(required = false) LocalDate endDate
    ) {
        UserPrincipal user = AuthController.currentUser();
        List<Map<String, Object>> rows;
        if ("parent".equals(user.roleCode())) {
            rows = jdbcTemplate.queryForList(
                    """
                    SELECT d.id, d.class_id, c.class_name, d.duty_date, d.student_id, s.student_name,
                           d.status, d.reminder_sent_at, d.changed_reason, d.created_at
                    FROM class_duty_schedules d
                    JOIN classes c ON c.id = d.class_id
                    JOIN students s ON s.id = d.student_id
                    JOIN student_guardians sg ON sg.student_id = d.student_id
                    WHERE sg.guardian_user_id = ?
                      AND sg.verified_status = 'approved'
                      AND (? IS NULL OR d.class_id = ?)
                      AND (? IS NULL OR d.duty_date >= ?)
                      AND (? IS NULL OR d.duty_date <= ?)
                    ORDER BY d.duty_date DESC, d.id DESC
                    LIMIT 300
                    """,
                    user.userId(),
                    classId,
                    classId,
                    startDate,
                    startDate,
                    endDate,
                    endDate
            );
        } else {
            rows = jdbcTemplate.queryForList(
                    """
                    SELECT d.id, d.class_id, c.class_name, d.duty_date, d.student_id, s.student_name,
                           d.status, d.reminder_sent_at, d.changed_reason, d.created_by_user_id, d.created_at
                    FROM class_duty_schedules d
                    JOIN classes c ON c.id = d.class_id
                    JOIN students s ON s.id = d.student_id
                    WHERE d.school_id = ?
                      AND (? IS NULL OR d.class_id = ?)
                      AND (? IS NULL OR d.duty_date >= ?)
                      AND (? IS NULL OR d.duty_date <= ?)
                    ORDER BY d.duty_date DESC, d.id DESC
                    LIMIT 300
                    """,
                    user.schoolId(),
                    classId,
                    classId,
                    startDate,
                    startDate,
                    endDate,
                    endDate
            );
        }
        return ApiResponse.ok(rows);
    }

    @PostMapping("/duty-schedules")
    public ApiResponse<Void> createDuty(@RequestBody @Validated CreateDutyRequest request) {
        UserPrincipal user = AuthController.currentUser();
        if ("parent".equals(user.roleCode())) {
            throw new IllegalArgumentException("家长不能发布值日安排");
        }
        jdbcTemplate.update(
                """
                INSERT INTO class_duty_schedules
                (school_id, class_id, duty_date, student_id, status, changed_reason, created_by_user_id, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, NOW(), NOW())
                ON DUPLICATE KEY UPDATE
                  status = VALUES(status),
                  changed_reason = VALUES(changed_reason),
                  updated_at = NOW()
                """,
                user.schoolId(),
                request.classId(),
                request.dutyDate(),
                request.studentId(),
                request.status(),
                request.changedReason(),
                user.userId()
        );
        return ApiResponse.ok("值日安排已保存", null);
    }

    @PostMapping("/duty-schedules/{dutyId}/status")
    public ApiResponse<Void> updateDutyStatus(@PathVariable Long dutyId, @RequestBody @Validated UpdateDutyStatusRequest request) {
        UserPrincipal user = AuthController.currentUser();
        if ("parent".equals(user.roleCode())) {
            throw new IllegalArgumentException("家长不能修改值日状态");
        }
        jdbcTemplate.update(
                """
                UPDATE class_duty_schedules
                SET status = ?, changed_reason = ?, reminder_sent_at = ?,
                    updated_at = NOW()
                WHERE id = ?
                """,
                request.status(),
                request.changedReason(),
                request.reminderSent() ? java.time.LocalDateTime.now() : null,
                dutyId
        );
        return ApiResponse.ok("值日状态已更新", null);
    }

    @PostMapping("/duty-schedules/{dutyId}/remind")
    public ApiResponse<Void> remindDuty(@PathVariable Long dutyId) {
        UserPrincipal user = AuthController.currentUser();
        if ("parent".equals(user.roleCode())) {
            throw new IllegalArgumentException("家长不能发送值日提醒");
        }
        jdbcTemplate.update(
                """
                UPDATE class_duty_schedules
                SET reminder_sent_at = NOW(), updated_at = NOW()
                WHERE id = ?
                """,
                dutyId
        );
        return ApiResponse.ok("值日提醒已发送", null);
    }

    public record SavePlanRequest(
            Long teacherUserId,
            @NotNull LocalDate weekStartDate,
            @NotNull LocalDate weekEndDate,
            @NotBlank String planContent
    ) {
    }

    public record ReviewPlanRequest(
            @NotBlank String reviewComment
    ) {
    }

    public record CreateDutyRequest(
            @NotNull Long classId,
            @NotNull LocalDate dutyDate,
            @NotNull Long studentId,
            @NotBlank String status,
            String changedReason
    ) {
    }

    public record UpdateDutyStatusRequest(
            @NotBlank String status,
            String changedReason,
            @NotNull Boolean reminderSent
    ) {
    }
}
