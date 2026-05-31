package com.schoolparent.backend.admin;

import com.schoolparent.backend.auth.AuthController;
import com.schoolparent.backend.auth.UserPrincipal;
import com.schoolparent.backend.common.ApiResponse;
import com.schoolparent.backend.common.RoleGuard;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Validated
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final JdbcTemplate jdbcTemplate;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public AdminController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // ==================== 用户管理 ====================

    @GetMapping("/users")
    public ApiResponse<Map<String, Object>> listUsers(
            @RequestParam(required = false) String role,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize
    ) {
        UserPrincipal user = AuthController.currentUser();
        RoleGuard.requireAdmin(user);

        List<Object> params = new java.util.ArrayList<>();
        params.add(user.schoolId());

        StringBuilder base = new StringBuilder("""
                FROM users u
                LEFT JOIN user_roles ur ON ur.user_id = u.id
                LEFT JOIN roles r ON r.id = ur.role_id
                WHERE u.school_id = ?
                """);
        if (role != null) {
            base.append(" AND r.role_code = '").append(role).append("'");
        }
        if (status != null) {
            base.append(" AND u.status = ").append(status);
        }
        if (keyword != null && !keyword.isBlank()) {
            base.append(" AND (u.real_name LIKE ? OR u.mobile LIKE ?)");
            params.add("%" + keyword + "%");
            params.add("%" + keyword + "%");
        }

        Object[] paramArr = params.toArray();

        // Count total
        int total = jdbcTemplate.queryForObject("SELECT COUNT(DISTINCT u.id) " + base.toString(), Integer.class, paramArr);

        // Paginated query
        String dataSql = """
                SELECT u.id, u.school_id, u.user_no, u.real_name, u.gender, u.mobile,
                       u.status, u.last_login_at, u.created_at,
                       r.role_code, r.role_name
                """ + base.toString() + " ORDER BY u.created_at DESC LIMIT " + pageSize + " OFFSET " + ((page - 1) * pageSize);

        List<Map<String, Object>> rows = jdbcTemplate.queryForList(dataSql, paramArr);
        return ApiResponse.ok(Map.of("rows", rows, "total", total));
    }

    @PostMapping("/users")
    public ApiResponse<Map<String, Object>> createUser(@RequestBody @Validated CreateUserRequest request) {
        UserPrincipal me = AuthController.currentUser();
        RoleGuard.requireAdmin(me);

        // Check mobile uniqueness
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM users WHERE mobile = ?", Integer.class, request.mobile());
        if (count != null && count > 0) {
            throw new IllegalArgumentException("手机号已存在");
        }

        String userNo = request.userNo() != null && !request.userNo().isBlank()
                ? request.userNo()
                : generateUserNo(request.roleCode());

        jdbcTemplate.update(
                """
                INSERT INTO users (school_id, user_no, real_name, mobile, password_hash, status, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, 1, NOW(), NOW())
                """,
                me.schoolId(), userNo, request.realName(), request.mobile(),
                passwordEncoder.encode(request.password() != null ? request.password() : "123456")
        );

        Long userId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);

        // Assign role
        jdbcTemplate.update(
                "INSERT INTO user_roles (user_id, role_id, scope_type, scope_id) SELECT ?, r.id, 'school', ? FROM roles r WHERE r.role_code = ?",
                userId, me.schoolId(), request.roleCode()
        );

        return ApiResponse.ok(Map.of("userId", userId, "userNo", userNo));
    }

    @PutMapping("/users/{id}")
    public ApiResponse<Void> updateUser(@PathVariable Long id, @RequestBody @Validated UpdateUserRequest request) {
        UserPrincipal me = AuthController.currentUser();
        RoleGuard.requireAdmin(me);

        jdbcTemplate.update(
                "UPDATE users SET real_name = ?, mobile = ?, updated_at = NOW() WHERE id = ? AND school_id = ?",
                request.realName(), request.mobile(), id, me.schoolId()
        );

        if (request.roleCode() != null) {
            jdbcTemplate.update("DELETE FROM user_roles WHERE user_id = ?", id);
            jdbcTemplate.update(
                    "INSERT INTO user_roles (user_id, role_id, scope_type, scope_id) SELECT ?, r.id, 'school', ? FROM roles r WHERE r.role_code = ?",
                    id, me.schoolId(), request.roleCode()
            );
        }
        return ApiResponse.ok("用户信息已更新", null);
    }

    @PatchMapping("/users/{id}/status")
    public ApiResponse<Void> toggleUserStatus(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        UserPrincipal me = AuthController.currentUser();
        RoleGuard.requireAdmin(me);
        Integer status = body.get("status");
        if (status == null || (status != 0 && status != 1)) {
            throw new IllegalArgumentException("status must be 0 or 1");
        }
        jdbcTemplate.update("UPDATE users SET status = ?, updated_at = NOW() WHERE id = ? AND school_id = ?",
                status, id, me.schoolId());
        return ApiResponse.ok("用户状态已更新", null);
    }

    // ==================== 学生管理 ====================

    @GetMapping("/students")
    public ApiResponse<Map<String, Object>> listStudents(
            @RequestParam(required = false) Long classId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String studentName,
            @RequestParam(required = false) String teacherName,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize
    ) {
        UserPrincipal me = AuthController.currentUser();
        RoleGuard.requireAdmin(me);

        List<Object> params = new java.util.ArrayList<>();
        params.add(me.schoolId());

        StringBuilder base = new StringBuilder("""
                FROM students s
                LEFT JOIN classes c ON c.id = s.class_id
                LEFT JOIN grades g ON g.id = c.grade_id
                LEFT JOIN student_guardians sg ON sg.student_id = s.id AND sg.verified_status = 'approved'
                LEFT JOIN users u ON u.id = sg.guardian_user_id
                WHERE s.school_id = ?
                """);
        if (classId != null) {
            base.append(" AND s.class_id = ").append(classId);
        }
        if (status != null && !status.isBlank()) {
            base.append(" AND s.status = '").append(status).append("'");
        }
        if (studentName != null && !studentName.isBlank()) {
            base.append(" AND s.student_name LIKE ?");
            params.add("%" + studentName + "%");
        }
        if (teacherName != null && !teacherName.isBlank()) {
            base.append(" AND s.class_id IN (SELECT cl.id FROM classes cl JOIN teacher_class_subjects tcs ON tcs.class_id = cl.id JOIN users t ON t.id = tcs.teacher_user_id WHERE t.real_name LIKE ?)");
            params.add("%" + teacherName + "%");
        }

        Object[] paramArr = params.toArray();

        // Count total
        int total = jdbcTemplate.queryForObject("SELECT COUNT(DISTINCT s.id) " + base.toString(), Integer.class, paramArr);

        // Paginated query
        String dataSql = """
                SELECT s.id, s.student_no, s.student_name, s.gender, s.birthday,
                       s.enrollment_date, s.status, s.created_at,
                       c.id AS class_id, c.class_name, c.class_no,
                       g.id AS grade_id, g.grade_name, g.grade_level,
                       GROUP_CONCAT(DISTINCT CONCAT(u.real_name, '(', sg.relation_type, ')') SEPARATOR ', ') AS guardians
                """ + base.toString() + " GROUP BY s.id ORDER BY s.created_at DESC LIMIT " + pageSize + " OFFSET " + ((page - 1) * pageSize);

        List<Map<String, Object>> rows = jdbcTemplate.queryForList(dataSql, paramArr);
        return ApiResponse.ok(Map.of("rows", rows, "total", total));
    }

    @PostMapping("/students")
    public ApiResponse<Map<String, Object>> createStudent(@RequestBody @Validated CreateStudentRequest request) {
        UserPrincipal me = AuthController.currentUser();
        RoleGuard.requireAdmin(me);

        String studentNo = request.studentNo() != null && !request.studentNo().isBlank()
                ? request.studentNo()
                : generateStudentNo();

        jdbcTemplate.update(
                """
                INSERT INTO students (school_id, class_id, student_no, student_name, gender, birthday, enrollment_date, status, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, 'active', NOW(), NOW())
                """,
                me.schoolId(), request.classId(), studentNo, request.studentName(),
                request.gender() != null ? request.gender() : "unknown",
                request.birthday(), request.enrollmentDate()
        );

        Long studentId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        return ApiResponse.ok(Map.of("studentId", studentId, "studentNo", studentNo));
    }

    @PutMapping("/students/{id}")
    public ApiResponse<Void> updateStudent(@PathVariable Long id, @RequestBody @Validated UpdateStudentRequest request) {
        UserPrincipal me = AuthController.currentUser();
        RoleGuard.requireAdmin(me);

        jdbcTemplate.update(
                """
                UPDATE students SET student_name = ?, class_id = ?, gender = ?, birthday = ?,
                       enrollment_date = ?, updated_at = NOW()
                WHERE id = ? AND school_id = ?
                """,
                request.studentName(), request.classId(),
                request.gender() != null ? request.gender() : "unknown",
                request.birthday(), request.enrollmentDate(),
                id, me.schoolId()
        );
        return ApiResponse.ok("学生信息已更新", null);
    }

    @PatchMapping("/students/{id}/status")
    public ApiResponse<Void> updateStudentStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        UserPrincipal me = AuthController.currentUser();
        RoleGuard.requireAdmin(me);
        String status = body.get("status");
        if (status == null || !status.matches("active|graduated|transferred|inactive")) {
            throw new IllegalArgumentException("无效的学生状态");
        }
        jdbcTemplate.update("UPDATE students SET status = ?, updated_at = NOW() WHERE id = ? AND school_id = ?",
                status, id, me.schoolId());
        return ApiResponse.ok("学生状态已更新", null);
    }

    // ==================== 监护关联 ====================

    @GetMapping("/students/{id}/guardians")
    public ApiResponse<List<Map<String, Object>>> listGuardians(@PathVariable Long id) {
        UserPrincipal me = AuthController.currentUser();
        RoleGuard.requireAdmin(me);

        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                """
                SELECT sg.id, sg.student_id, sg.guardian_user_id, u.real_name, u.mobile,
                       sg.relation_type, sg.is_primary, sg.verified_status
                FROM student_guardians sg
                JOIN users u ON u.id = sg.guardian_user_id
                WHERE sg.student_id = ?
                """, id
        );
        return ApiResponse.ok(rows);
    }

    @PostMapping("/students/{id}/guardians")
    public ApiResponse<Void> assignGuardian(@PathVariable Long id, @RequestBody @Validated AssignGuardianRequest request) {
        UserPrincipal me = AuthController.currentUser();
        RoleGuard.requireAdmin(me);

        jdbcTemplate.update(
                """
                INSERT INTO student_guardians (student_id, guardian_user_id, relation_type, is_primary, verified_status, created_at, updated_at)
                VALUES (?, ?, ?, ?, 'approved', NOW(), NOW())
                ON DUPLICATE KEY UPDATE relation_type = VALUES(relation_type), verified_status = 'approved', updated_at = NOW()
                """,
                id, request.guardianUserId(), request.relationType(), request.isPrimary() ? 1 : 0
        );
        return ApiResponse.ok("监护人已关联", null);
    }

    @DeleteMapping("/students/{id}/guardians/{guardianId}")
    public ApiResponse<Void> removeGuardian(@PathVariable Long id, @PathVariable Long guardianId) {
        UserPrincipal me = AuthController.currentUser();
        RoleGuard.requireAdmin(me);

        jdbcTemplate.update("DELETE FROM student_guardians WHERE id = ? AND student_id = ?", guardianId, id);
        return ApiResponse.ok("监护人已解除", null);
    }

    // ==================== 班级管理 ====================

    @GetMapping("/classes")
    public ApiResponse<List<Map<String, Object>>> listClasses() {
        UserPrincipal me = AuthController.currentUser();
        RoleGuard.requireAdmin(me);

        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                """
                SELECT c.id, c.class_name, c.class_no, c.status,
                       g.id AS grade_id, g.grade_name, g.grade_level,
                       u.id AS homeroom_teacher_id, u.real_name AS homeroom_teacher_name
                FROM classes c
                LEFT JOIN grades g ON g.id = c.grade_id
                LEFT JOIN users u ON u.id = c.homeroom_teacher_id
                WHERE c.school_id = ?
                ORDER BY g.grade_level, c.class_name
                """,
                me.schoolId()
        );
        return ApiResponse.ok(rows);
    }

    @PostMapping("/classes")
    public ApiResponse<Map<String, Object>> createClass(@RequestBody @Validated CreateClassRequest request) {
        UserPrincipal me = AuthController.currentUser();
        RoleGuard.requireAdmin(me);

        jdbcTemplate.update(
                """
                INSERT INTO classes (school_id, grade_id, class_name, class_no, homeroom_teacher_id, status, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, 1, NOW(), NOW())
                """,
                me.schoolId(), request.gradeId(), request.className(),
                request.classNo(), request.homeroomTeacherId()
        );

        Long classId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        return ApiResponse.ok(Map.of("classId", classId));
    }

    @PutMapping("/classes/{id}")
    public ApiResponse<Void> updateClass(@PathVariable Long id, @RequestBody @Validated UpdateClassRequest request) {
        UserPrincipal me = AuthController.currentUser();
        RoleGuard.requireAdmin(me);

        jdbcTemplate.update(
                """
                UPDATE classes SET grade_id = ?, class_name = ?, class_no = ?,
                       homeroom_teacher_id = ?, updated_at = NOW()
                WHERE id = ? AND school_id = ?
                """,
                request.gradeId(), request.className(), request.classNo(),
                request.homeroomTeacherId(), id, me.schoolId()
        );
        return ApiResponse.ok("班级已更新", null);
    }

    @PatchMapping("/classes/{id}/status")
    public ApiResponse<Void> toggleClassStatus(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        UserPrincipal me = AuthController.currentUser();
        RoleGuard.requireAdmin(me);
        Integer status = body.get("status");
        if (status == null || (status != 0 && status != 1)) {
            throw new IllegalArgumentException("status must be 0 or 1");
        }
        jdbcTemplate.update("UPDATE classes SET status = ?, updated_at = NOW() WHERE id = ? AND school_id = ?",
                status, id, me.schoolId());
        return ApiResponse.ok("班级状态已更新", null);
    }

    // ==================== 年级管理 ====================

    @GetMapping("/grades")
    public ApiResponse<List<Map<String, Object>>> listGrades() {
        UserPrincipal me = AuthController.currentUser();
        RoleGuard.requireAdmin(me);

        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT id, grade_name, grade_level, academic_year, status, created_at FROM grades WHERE school_id = ? ORDER BY grade_level",
                me.schoolId()
        );
        return ApiResponse.ok(rows);
    }

    @PostMapping("/grades")
    public ApiResponse<Map<String, Object>> createGrade(@RequestBody @Validated CreateGradeRequest request) {
        UserPrincipal me = AuthController.currentUser();
        RoleGuard.requireAdmin(me);

        jdbcTemplate.update(
                "INSERT INTO grades (school_id, grade_name, grade_level, academic_year, status, created_at, updated_at) VALUES (?, ?, ?, ?, 1, NOW(), NOW())",
                me.schoolId(), request.gradeName(), request.gradeLevel(), request.academicYear()
        );

        Long gradeId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        return ApiResponse.ok(Map.of("gradeId", gradeId));
    }

    @PutMapping("/grades/{id}")
    public ApiResponse<Void> updateGrade(@PathVariable Long id, @RequestBody @Validated UpdateGradeRequest request) {
        UserPrincipal me = AuthController.currentUser();
        RoleGuard.requireAdmin(me);

        jdbcTemplate.update(
                "UPDATE grades SET grade_name = ?, grade_level = ?, academic_year = ?, updated_at = NOW() WHERE id = ? AND school_id = ?",
                request.gradeName(), request.gradeLevel(), request.academicYear(), id, me.schoolId()
        );
        return ApiResponse.ok("年级已更新", null);
    }

    @PatchMapping("/grades/{id}/status")
    public ApiResponse<Void> toggleGradeStatus(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        UserPrincipal me = AuthController.currentUser();
        RoleGuard.requireAdmin(me);
        Integer status = body.get("status");
        if (status == null || (status != 0 && status != 1)) {
            throw new IllegalArgumentException("status must be 0 or 1");
        }
        jdbcTemplate.update("UPDATE grades SET status = ?, updated_at = NOW() WHERE id = ? AND school_id = ?",
                status, id, me.schoolId());
        // Also cascade to classes under this grade
        jdbcTemplate.update("UPDATE classes SET status = ?, updated_at = NOW() WHERE grade_id = ? AND school_id = ?",
                status, id, me.schoolId());
        return ApiResponse.ok("年级状态已更新", null);
    }

    // ==================== 教师列表（下拉选择用） ====================

    @GetMapping("/teachers")
    public ApiResponse<List<Map<String, Object>>> listTeachers() {
        UserPrincipal me = AuthController.currentUser();
        RoleGuard.requireAdmin(me);

        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                """
                SELECT u.id, u.real_name, u.mobile, r.role_code, r.role_name
                FROM users u
                JOIN user_roles ur ON ur.user_id = u.id
                JOIN roles r ON r.id = ur.role_id
                WHERE u.school_id = ? AND u.status = 1
                  AND r.role_code IN ('homeroom_teacher', 'subject_teacher')
                ORDER BY u.real_name
                """,
                me.schoolId()
        );
        return ApiResponse.ok(rows);
    }

    // ==================== 工具方法 ====================

    private String generateUserNo(String roleCode) {
        String prefix = switch (roleCode) {
            case "homeroom_teacher", "subject_teacher" -> "T";
            case "parent" -> "P";
            case "school_admin" -> "A";
            default -> "U";
        };
        String max = jdbcTemplate.queryForObject(
                "SELECT MAX(user_no) FROM users WHERE user_no LIKE ?", String.class, prefix + "%");
        int next = 1001;
        if (max != null && max.length() > 1) {
            try { next = Integer.parseInt(max.substring(1)) + 1; } catch (NumberFormatException e) { /* ignore */ }
        }
        return prefix + next;
    }

    private String generateStudentNo() {
        String max = jdbcTemplate.queryForObject(
                "SELECT MAX(student_no) FROM students WHERE student_no LIKE 'S%'", String.class);
        int next = 1001;
        if (max != null && max.length() > 1) {
            try { next = Integer.parseInt(max.substring(1)) + 1; } catch (NumberFormatException e) { /* ignore */ }
        }
        return "S" + next;
    }

    // ==================== Request Records ====================

    public record CreateUserRequest(
            String userNo,
            @NotBlank String realName,
            @NotBlank String mobile,
            String password,
            @NotBlank String roleCode
    ) {}

    public record UpdateUserRequest(
            @NotBlank String realName,
            @NotBlank String mobile,
            String roleCode
    ) {}

    public record CreateStudentRequest(
            String studentNo,
            @NotBlank String studentName,
            @NotNull Long classId,
            String gender,
            String birthday,
            String enrollmentDate
    ) {}

    public record UpdateStudentRequest(
            @NotBlank String studentName,
            @NotNull Long classId,
            String gender,
            String birthday,
            String enrollmentDate
    ) {}

    public record AssignGuardianRequest(
            @NotNull Long guardianUserId,
            @NotBlank String relationType,
            boolean isPrimary
    ) {
    }

    public record CreateGradeRequest(
            @NotBlank String gradeName,
            @NotNull Integer gradeLevel,
            @NotBlank String academicYear
    ) {}

    public record UpdateGradeRequest(
            @NotBlank String gradeName,
            @NotNull Integer gradeLevel,
            @NotBlank String academicYear
    ) {}

    public record CreateClassRequest(
            @NotBlank String className,
            String classNo,
            @NotNull Long gradeId,
            Long homeroomTeacherId
    ) {}

    public record UpdateClassRequest(
            @NotBlank String className,
            String classNo,
            @NotNull Long gradeId,
            Long homeroomTeacherId
    ) {}
}
