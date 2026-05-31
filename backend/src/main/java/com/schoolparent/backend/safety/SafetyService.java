package com.schoolparent.backend.safety;

import com.schoolparent.backend.audit.OperationLogService;
import com.schoolparent.backend.auth.UserPrincipal;
import com.schoolparent.backend.common.BusinessException;
import com.schoolparent.backend.common.RoleGuard;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class SafetyService {

    private final SafetyRepository repository;
    private final OperationLogService operationLogService;

    public SafetyService(SafetyRepository repository, OperationLogService operationLogService) {
        this.repository = repository;
        this.operationLogService = operationLogService;
    }

    @Transactional
    public Map<String, Object> createIncident(
            UserPrincipal user,
            Long classId,
            Long studentId,
            String incidentLevel,
            String incidentType,
            String incidentTitle,
            String incidentDetail,
            LocalDateTime occurrenceTime,
            HttpServletRequest request
    ) {
        RoleGuard.requireTeacherOrAdmin(user);
        repository.createIncident(
                user.schoolId(),
                classId,
                studentId,
                incidentLevel,
                incidentType,
                incidentTitle,
                incidentDetail,
                occurrenceTime,
                user.userId()
        );
        Long id = repository.lastId();
        repository.notifyIncident(id);
        operationLogService.log(user, "safety", "create_incident", "incident", id, "success", "{\"level\":\"" + incidentLevel + "\"}", request);
        return Map.of("incidentId", id);
    }

    @Transactional
    public void closeIncident(UserPrincipal user, Long incidentId, String handlingResult, HttpServletRequest request) {
        RoleGuard.requireAny(user, "school_admin", "homeroom_teacher");
        int updated = repository.closeIncident(incidentId, handlingResult);
        if (updated == 0) {
            throw BusinessException.notFound("安全事件不存在");
        }
        operationLogService.log(user, "safety", "close_incident", "incident", incidentId, "success", "{}", request);
    }

    public List<Map<String, Object>> list(UserPrincipal user, String handlingStatus) {
        if ("parent".equals(user.roleCode())) {
            return repository.listForParent(user.userId(), handlingStatus);
        }
        return repository.listForStaff(user.schoolId(), handlingStatus);
    }
}
