package com.schoolparent.backend.audit;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class OperationLogRepository {

    private final JdbcTemplate jdbcTemplate;

    public OperationLogRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void insert(
            Long schoolId,
            Long operatorUserId,
            String moduleCode,
            String actionCode,
            String targetType,
            Long targetId,
            String operationResult,
            String ipAddress,
            String userAgent,
            String extraData
    ) {
        jdbcTemplate.update(
                """
                INSERT INTO operation_logs
                (school_id, operator_user_id, module_code, action_code, target_type, target_id, operation_result, ip_address, user_agent, extra_data, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, CAST(? AS JSON), NOW())
                """,
                schoolId,
                operatorUserId,
                moduleCode,
                actionCode,
                targetType,
                targetId,
                operationResult,
                ipAddress,
                userAgent,
                extraData
        );
    }
}
