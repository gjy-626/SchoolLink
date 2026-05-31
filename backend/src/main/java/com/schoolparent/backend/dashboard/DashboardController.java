package com.schoolparent.backend.dashboard;

import com.schoolparent.backend.auth.AuthController;
import com.schoolparent.backend.auth.UserPrincipal;
import com.schoolparent.backend.common.ApiResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final JdbcTemplate jdbcTemplate;

    public DashboardController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/my-classes")
    public ApiResponse<List<Map<String, Object>>> myClasses() {
        UserPrincipal user = AuthController.currentUser();
        List<Map<String, Object>> classes = jdbcTemplate.queryForList(
                """
                SELECT c.id, c.class_name, c.class_no, g.grade_name, g.grade_level
                FROM classes c
                JOIN grades g ON g.id = c.grade_id
                WHERE c.homeroom_teacher_id = ? AND c.status = 1
                ORDER BY g.grade_level, c.class_name
                """,
                user.userId()
        );
        return ApiResponse.ok(classes);
    }

    @GetMapping("/class-students")
    public ApiResponse<List<Map<String, Object>>> classStudents(@RequestParam Long classId) {
        UserPrincipal user = AuthController.currentUser();
        List<Map<String, Object>> students = jdbcTemplate.queryForList(
                """
                SELECT s.id, s.student_name, s.student_no
                FROM students s
                JOIN classes c ON c.id = s.class_id
                WHERE s.class_id = ? AND s.school_id = ? AND s.status = 'active'
                ORDER BY s.student_name
                """,
                classId, user.schoolId()
        );
        return ApiResponse.ok(students);
    }

    @GetMapping("/student-teachers")
    public ApiResponse<List<Map<String, Object>>> studentTeachers(@RequestParam Long studentId) {
        UserPrincipal user = AuthController.currentUser();
        List<Map<String, Object>> teachers = jdbcTemplate.queryForList(
                """
                SELECT ht.id AS teacher_user_id, ht.real_name AS teacher_name, '班主任' AS subject_name
                FROM students s
                JOIN classes c ON c.id = s.class_id
                JOIN users ht ON ht.id = c.homeroom_teacher_id
                WHERE s.id = ? AND s.school_id = ? AND c.homeroom_teacher_id IS NOT NULL

                UNION

                SELECT tu.id, tu.real_name, tcs.subject_name
                FROM students s
                JOIN classes c ON c.id = s.class_id
                JOIN teacher_class_subjects tcs ON tcs.class_id = c.id
                JOIN users tu ON tu.id = tcs.teacher_user_id
                WHERE s.id = ? AND s.school_id = ?

                ORDER BY subject_name DESC, teacher_name
                """,
                studentId, user.schoolId(),
                studentId, user.schoolId()
        );
        return ApiResponse.ok(teachers);
    }

    @GetMapping("/overview")
    public ApiResponse<Map<String, Object>> overview() {
        UserPrincipal user = AuthController.currentUser();
        Map<String, Object> data = switch (user.roleCode()) {
            case "school_admin" -> adminOverview();
            case "homeroom_teacher", "subject_teacher" -> teacherOverview(user.userId());
            default -> parentOverview(user.userId());
        };
        return ApiResponse.ok(data);
    }

    private Map<String, Object> adminOverview() {
        Integer userCount = jdbcTemplate.queryForObject("SELECT COUNT(1) FROM users WHERE status = 1", Integer.class);
        Integer studentCount = jdbcTemplate.queryForObject("SELECT COUNT(1) FROM students WHERE status = 'active'", Integer.class);
        Integer pendingLeave = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM leave_requests WHERE approve_status = 'pending'",
                Integer.class
        );
        Integer publishedNotice = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM notices WHERE status = 'published'",
                Integer.class
        );
        return Map.of(
                "roleTitle", "管理员驾驶舱",
                "kpi", Map.of(
                        "activeUsers", userCount == null ? 0 : userCount,
                        "activeStudents", studentCount == null ? 0 : studentCount,
                        "pendingLeave", pendingLeave == null ? 0 : pendingLeave,
                        "publishedNotice", publishedNotice == null ? 0 : publishedNotice
                )
        );
    }

    private Map<String, Object> teacherOverview(Long teacherUserId) {
        Integer myAssignments = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM assignments WHERE teacher_user_id = ?",
                Integer.class,
                teacherUserId
        );
        Integer needApprove = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(1)
                FROM leave_requests lr
                JOIN students s ON s.id = lr.student_id
                JOIN classes c ON c.id = s.class_id
                WHERE c.homeroom_teacher_id = ?
                  AND lr.approve_status = 'pending'
                """,
                Integer.class,
                teacherUserId
        );
        Integer myNotices = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM notices WHERE publisher_user_id = ?",
                Integer.class,
                teacherUserId
        );
        return Map.of(
                "roleTitle", "教师工作台",
                "kpi", Map.of(
                        "myAssignments", myAssignments == null ? 0 : myAssignments,
                        "pendingLeaveApprove", needApprove == null ? 0 : needApprove,
                        "myNotices", myNotices == null ? 0 : myNotices
                )
        );
    }

    private Map<String, Object> parentOverview(Long parentUserId) {
        Integer studentCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM student_guardians WHERE guardian_user_id = ? AND verified_status = 'approved'",
                Integer.class,
                parentUserId
        );
        Integer unreadNotices = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM notice_recipients WHERE parent_user_id = ? AND read_at IS NULL",
                Integer.class,
                parentUserId
        );
        Integer pendingLeave = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM leave_requests WHERE parent_user_id = ? AND approve_status = 'pending'",
                Integer.class,
                parentUserId
        );
        return Map.of(
                "roleTitle", "家长主页",
                "kpi", Map.of(
                        "linkedStudents", studentCount == null ? 0 : studentCount,
                        "unreadNotices", unreadNotices == null ? 0 : unreadNotices,
                        "pendingLeaves", pendingLeave == null ? 0 : pendingLeave
                )
        );
    }
}
