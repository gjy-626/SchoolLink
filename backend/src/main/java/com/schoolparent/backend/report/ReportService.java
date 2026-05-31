package com.schoolparent.backend.report;

import com.schoolparent.backend.auth.UserPrincipal;
import com.schoolparent.backend.common.RoleGuard;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class ReportService {

    private final ReportRepository repository;

    public ReportService(ReportRepository repository) {
        this.repository = repository;
    }

    public Map<String, Object> overview(UserPrincipal user, Long classId, LocalDate fromDate, LocalDate toDate) {
        RoleGuard.requireAny(user, "school_admin", "homeroom_teacher");
        return repository.overview(user.schoolId(), classId, fromDate, toDate);
    }

    public List<Map<String, Object>> leaveTrend(UserPrincipal user, LocalDate fromDate, LocalDate toDate) {
        RoleGuard.requireAny(user, "school_admin", "homeroom_teacher");
        return repository.leaveTrend(user.schoolId(), fromDate, toDate);
    }
}
