package com.schoolparent.backend.pickup;

import com.schoolparent.backend.audit.OperationLogService;
import com.schoolparent.backend.auth.UserPrincipal;
import com.schoolparent.backend.common.BusinessException;
import com.schoolparent.backend.common.RoleGuard;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class PickupService {

    private final PickupRepository repository;
    private final OperationLogService operationLogService;

    public PickupService(PickupRepository repository, OperationLogService operationLogService) {
        this.repository = repository;
        this.operationLogService = operationLogService;
    }

    public void saveContact(UserPrincipal user, Long studentId, String name, String mobile, String relationType, boolean authorized, boolean temporary, LocalDateTime validFrom, LocalDateTime validTo, HttpServletRequest request) {
        RoleGuard.requireAny(user, "parent", "school_admin", "homeroom_teacher", "subject_teacher");
        repository.saveContact(studentId, name, mobile, relationType, authorized, temporary, validFrom, validTo);
        operationLogService.log(user, "pickup", "save_contact", "student", studentId, "success", "{\"temporary\":" + temporary + "}", request);
    }

    public List<Map<String, Object>> listContacts(UserPrincipal user, Long studentId) {
        if ("parent".equals(user.roleCode())) {
            // 家长仅查看自己绑定学生接送人
            return repository.listContacts(studentId);
        }
        return repository.listContacts(studentId);
    }

    public void saveRecord(UserPrincipal user, Long studentId, String pickupType, Long pickupContactId, String note, HttpServletRequest request) {
        RoleGuard.requireTeacherOrAdmin(user);
        String verifyResult = "pass";
        if (pickupContactId != null) {
            Integer authorized = repository.isContactAuthorized(pickupContactId);
            if (authorized == null || authorized == 0) {
                verifyResult = "manual_check";
            } else {
                Map<String, Object> contact = repository.getContact(pickupContactId);
                Integer temporary = ((Number) contact.get("is_temporary")).intValue();
                if (temporary == 1) {
                    LocalDateTime validFrom = contact.get("valid_from") == null ? null : ((java.sql.Timestamp) contact.get("valid_from")).toLocalDateTime();
                    LocalDateTime validTo = contact.get("valid_to") == null ? null : ((java.sql.Timestamp) contact.get("valid_to")).toLocalDateTime();
                    LocalDateTime now = LocalDateTime.now();
                    if ((validFrom != null && now.isBefore(validFrom)) || (validTo != null && now.isAfter(validTo))) {
                        verifyResult = "manual_check";
                    }
                }
            }
        }
        repository.saveRecord(user.schoolId(), studentId, pickupType, user.userId(), pickupContactId, verifyResult, note);
        operationLogService.log(user, "pickup", "save_record", "student", studentId, "success", "{\"verify\":\"" + verifyResult + "\"}", request);
    }

    public List<Map<String, Object>> listRecords(UserPrincipal user, Long studentId) {
        if ("parent".equals(user.roleCode())) {
            return repository.listRecordsForParent(user.userId(), studentId);
        }
        return repository.listRecordsForStaff(user.schoolId(), studentId);
    }
}
