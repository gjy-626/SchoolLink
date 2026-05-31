package com.schoolparent.backend.audit;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Repository
public class AuditQueryRepository {

    private final JdbcTemplate jdbcTemplate;

    public AuditQueryRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Map<String, Object>> list(
            Long schoolId,
            String moduleCode,
            Long operatorUserId,
            LocalDate fromDate,
            LocalDate toDate
    ) {
        return jdbcTemplate.queryForList(
                """
                SELECT id, operator_user_id, module_code, action_code, target_type, target_id, operation_result,
                       ip_address, user_agent, extra_data, created_at
                FROM operation_logs
                WHERE school_id = ?
                  AND (? IS NULL OR module_code = ?)
                  AND (? IS NULL OR operator_user_id = ?)
                  AND (? IS NULL OR DATE(created_at) >= ?)
                  AND (? IS NULL OR DATE(created_at) <= ?)
                ORDER BY created_at DESC
                LIMIT 500
                """,
                schoolId,
                moduleCode,
                moduleCode,
                operatorUserId,
                operatorUserId,
                fromDate,
                fromDate,
                toDate,
                toDate
        );
    }
}
