package com.schoolparent.backend.auth;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class AuthService {

    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthService(JdbcTemplate jdbcTemplate, PasswordEncoder passwordEncoder, JwtTokenProvider jwtTokenProvider) {
        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    public Map<String, Object> register(String realName, String mobile, String password, String roleCode) {
        if (!List.of("school_admin", "homeroom_teacher", "subject_teacher", "parent").contains(roleCode)) {
            throw new IllegalArgumentException("角色不合法");
        }
        Integer exists = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM users WHERE mobile = ?",
                Integer.class,
                mobile
        );
        if (exists != null && exists > 0) {
            throw new IllegalArgumentException("手机号已注册");
        }

        String hash = passwordEncoder.encode(password);
        jdbcTemplate.update(
                "INSERT INTO users (school_id, user_no, real_name, mobile, password_hash, created_at, updated_at) VALUES (1, ?, ?, ?, ?, ?, ?)",
                "U" + System.currentTimeMillis(),
                realName,
                mobile,
                hash,
                LocalDateTime.now(),
                LocalDateTime.now()
        );

        Long userId = jdbcTemplate.queryForObject("SELECT id FROM users WHERE mobile = ?", Long.class, mobile);
        Long roleId = jdbcTemplate.queryForObject("SELECT id FROM roles WHERE role_code = ?", Long.class, roleCode);
        jdbcTemplate.update(
                "INSERT INTO user_roles (user_id, role_id, scope_type, scope_id) VALUES (?, ?, 'school', 1)",
                userId,
                roleId
        );

        UserPrincipal principal = new UserPrincipal(userId, 1L, roleCode, realName);
        String token = jwtTokenProvider.generateToken(principal);
        return Map.of(
                "token", token,
                "user", Map.of(
                        "id", userId,
                        "realName", realName,
                        "mobile", mobile,
                        "roleCode", roleCode
                )
        );
    }

    public Map<String, Object> login(String mobile, String password) {
        List<Map<String, Object>> users = jdbcTemplate.queryForList(
                """
                SELECT u.id, u.real_name, u.password_hash, u.school_id, r.role_code
                FROM users u
                JOIN user_roles ur ON ur.user_id = u.id
                JOIN roles r ON r.id = ur.role_id
                WHERE u.mobile = ?
                ORDER BY ur.id ASC
                LIMIT 1
                """,
                mobile
        );
        if (users.isEmpty()) {
            throw new IllegalArgumentException("账号不存在");
        }
        Map<String, Object> user = users.get(0);
        String passwordHash = (String) user.get("password_hash");
        boolean passwordValid;
        if (passwordHash != null && (passwordHash.startsWith("$2a$") || passwordHash.startsWith("$2b$") || passwordHash.startsWith("$2y$"))) {
            passwordValid = passwordEncoder.matches(password, passwordHash);
        } else {
            // 兼容测试数据中的明文密码，便于课堂演示；生产环境请统一使用 BCrypt。
            passwordValid = password.equals(passwordHash);
        }
        if (!passwordValid) {
            throw new IllegalArgumentException("密码错误");
        }
        UserPrincipal principal = new UserPrincipal(
                ((Number) user.get("id")).longValue(),
                ((Number) user.get("school_id")).longValue(),
                (String) user.get("role_code"),
                (String) user.get("real_name")
        );
        String token = jwtTokenProvider.generateToken(principal);
        jdbcTemplate.update("UPDATE users SET last_login_at = ? WHERE id = ?", LocalDateTime.now(), principal.userId());
        return Map.of(
                "token", token,
                "user", Map.of(
                        "id", principal.userId(),
                        "realName", principal.realName(),
                        "mobile", mobile,
                        "roleCode", principal.roleCode()
                )
        );
    }
}
