package com.schoolparent.backend.audit;

import com.schoolparent.backend.auth.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

@Service
public class OperationLogService {

    private final OperationLogRepository repository;

    public OperationLogService(OperationLogRepository repository) {
        this.repository = repository;
    }

    public void log(
            UserPrincipal operator,
            String moduleCode,
            String actionCode,
            String targetType,
            Long targetId,
            String operationResult,
            String extraData,
            HttpServletRequest request
    ) {
        String ipAddress = request == null ? null : request.getRemoteAddr();
        String userAgent = request == null ? null : request.getHeader("User-Agent");
        repository.insert(
                operator.schoolId(),
                operator.userId(),
                moduleCode,
                actionCode,
                targetType,
                targetId,
                operationResult,
                ipAddress,
                userAgent,
                extraData == null ? "{}" : extraData
        );
    }
}
