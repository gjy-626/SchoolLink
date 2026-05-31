package com.schoolparent.backend.audit;

import com.schoolparent.backend.auth.UserPrincipal;
import com.schoolparent.backend.common.RoleGuard;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class AuditQueryService {

    private final AuditQueryRepository repository;

    public AuditQueryService(AuditQueryRepository repository) {
        this.repository = repository;
    }

    public List<Map<String, Object>> list(
            UserPrincipal user,
            String moduleCode,
            Long operatorUserId,
            LocalDate fromDate,
            LocalDate toDate
    ) {
        RoleGuard.requireAny(user, "school_admin", "auditor");
        return repository.list(user.schoolId(), moduleCode, operatorUserId, fromDate, toDate);
    }
}
