package com.schoolparent.backend.student;

import com.schoolparent.backend.auth.AuthController;
import com.schoolparent.backend.auth.UserPrincipal;
import com.schoolparent.backend.common.ApiResponse;
import com.schoolparent.backend.common.RoleGuard;
import jakarta.validation.constraints.NotBlank;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Validated
@RestController
@RequestMapping("/api/students")
public class StudentController {

    private final JdbcTemplate jdbcTemplate;

    public StudentController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Get currently linked students for the logged-in parent.
     */
    @GetMapping("/my")
    public ApiResponse<List<Map<String, Object>>> myStudents() {
        UserPrincipal user = AuthController.currentUser();
        RoleGuard.requireParent(user);

        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                """
                SELECT s.id, s.student_no, s.student_name, s.gender,
                       c.id AS class_id, c.class_name, c.class_no,
                       g.id AS grade_id, g.grade_name, g.grade_level,
                       sch.school_name,
                       sg.relation_type, sg.is_primary, sg.verified_status
                FROM student_guardians sg
                JOIN students s ON s.id = sg.student_id
                LEFT JOIN classes c ON c.id = s.class_id
                LEFT JOIN grades g ON g.id = c.grade_id
                LEFT JOIN schools sch ON sch.id = s.school_id
                WHERE sg.guardian_user_id = ?
                ORDER BY sg.is_primary DESC, s.student_name ASC
                """,
                user.userId()
        );
        return ApiResponse.ok(rows);
    }

    /**
     * Parent self-binds to a student by entering the student's student_no.
     */
    @PostMapping("/bind")
    public ApiResponse<Map<String, Object>> bindStudent(@RequestBody @Validated BindRequest request) {
        UserPrincipal user = AuthController.currentUser();
        RoleGuard.requireParent(user);

        // Find the student by student_no within the same school
        List<Map<String, Object>> students = jdbcTemplate.queryForList(
                "SELECT id, student_name, class_id FROM students WHERE student_no = ? AND school_id = ? AND status = 'active'",
                request.studentNo(),
                user.schoolId()
        );
        if (students.isEmpty()) {
            throw new IllegalArgumentException("未找到该学生，请确认学号是否正确");
        }
        Long studentId = ((Number) students.get(0).get("id")).longValue();

        // Check if already linked
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM student_guardians WHERE student_id = ? AND guardian_user_id = ?",
                Integer.class,
                studentId,
                user.userId()
        );
        if (count != null && count > 0) {
            throw new IllegalArgumentException("您已绑定过该学生");
        }

        // Insert guardian relationship (auto-approved for parent self-service)
        jdbcTemplate.update(
                """
                INSERT INTO student_guardians (student_id, guardian_user_id, relation_type, is_primary, verified_status, created_at, updated_at)
                VALUES (?, ?, ?, ?, 'approved', NOW(), NOW())
                ON DUPLICATE KEY UPDATE relation_type = VALUES(relation_type), verified_status = 'approved', updated_at = NOW()
                """,
                studentId,
                user.userId(),
                request.relationType(),
                request.isPrimary() ? 1 : 0
        );

        String studentName = (String) students.get(0).get("student_name");
        return ApiResponse.ok(Map.of(
                "studentId", studentId,
                "studentName", studentName,
                "studentNo", request.studentNo()
        ));
    }

    public record BindRequest(
            @NotBlank String studentNo,
            @NotBlank String relationType,
            boolean isPrimary
    ) {
    }
}
