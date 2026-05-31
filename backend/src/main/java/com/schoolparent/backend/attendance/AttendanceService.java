package com.schoolparent.backend.attendance;

import com.schoolparent.backend.audit.OperationLogService;
import com.schoolparent.backend.auth.UserPrincipal;
import com.schoolparent.backend.common.BusinessException;
import com.schoolparent.backend.common.RoleGuard;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class AttendanceService {

    private final AttendanceRepository repository;
    private final OperationLogService operationLogService;

    public AttendanceService(AttendanceRepository repository, OperationLogService operationLogService) {
        this.repository = repository;
        this.operationLogService = operationLogService;
    }

    @Transactional
    public void saveRecord(UserPrincipal user, Long classId, Long studentId, LocalDate attendanceDate, String status, String remark, HttpServletRequest request) {
        RoleGuard.requireTeacherOrAdmin(user);
        repository.upsert(user.schoolId(), classId, studentId, attendanceDate, status, remark, user.userId());
        operationLogService.log(user, "attendance", "save_record", "student", studentId, "success", "{\"status\":\"" + status + "\"}", request);
    }

    @Transactional
    public void correctRecord(UserPrincipal user, Long id, String status, String reason, HttpServletRequest request) {
        RoleGuard.requireTeacherOrAdmin(user);
        int updated = repository.correct(id, status, reason, user.userId());
        if (updated == 0) {
            throw BusinessException.notFound("考勤记录不存在");
        }
        operationLogService.log(user, "attendance", "correct_record", "attendance_record", id, "success", "{\"status\":\"" + status + "\"}", request);
    }

    public List<Map<String, Object>> list(UserPrincipal user, LocalDate from, LocalDate to, Long classId, Long studentId) {
        if ("parent".equals(user.roleCode())) {
            return repository.listForParent(user.userId(), from, to, studentId);
        }
        return repository.listForStaff(user.schoolId(), from, to, classId, studentId);
    }
}
