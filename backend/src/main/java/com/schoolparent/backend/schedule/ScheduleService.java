package com.schoolparent.backend.schedule;

import com.schoolparent.backend.audit.OperationLogService;
import com.schoolparent.backend.auth.UserPrincipal;
import com.schoolparent.backend.common.RoleGuard;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class ScheduleService {

    private final ScheduleRepository repository;
    private final OperationLogService operationLogService;

    public ScheduleService(ScheduleRepository repository, OperationLogService operationLogService) {
        this.repository = repository;
        this.operationLogService = operationLogService;
    }

    public void saveSchedule(
            UserPrincipal user,
            Long classId,
            Integer weekday,
            Integer periodNo,
            String subjectName,
            Long teacherUserId,
            String startTime,
            String endTime,
            HttpServletRequest request
    ) {
        RoleGuard.requireTeacherOrAdmin(user);
        repository.upsertSchedule(user.schoolId(), classId, weekday, periodNo, subjectName, teacherUserId, startTime, endTime);
        operationLogService.log(user, "schedule", "save_schedule", "class", classId, "success", "{\"weekday\":" + weekday + "}", request);
    }

    public List<Map<String, Object>> listSchedules(UserPrincipal user, Long classId, Integer weekday) {
        if ("parent".equals(user.roleCode())) {
            return repository.parentWeekView(user.userId(), classId, weekday);
        }
        return repository.listSchedules(user.schoolId(), classId, weekday);
    }

    public void adjustSchedule(
            UserPrincipal user,
            Long classId,
            Long scheduleId,
            LocalDate adjustedDate,
            Integer originalPeriodNo,
            Integer newPeriodNo,
            String originalSubject,
            String newSubject,
            String reason,
            HttpServletRequest request
    ) {
        RoleGuard.requireTeacherOrAdmin(user);
        repository.createAdjustment(
                user.schoolId(),
                classId,
                scheduleId,
                adjustedDate,
                originalPeriodNo,
                newPeriodNo,
                originalSubject,
                newSubject,
                reason,
                user.userId()
        );
        operationLogService.log(user, "schedule", "adjust_schedule", "class", classId, "success", "{\"date\":\"" + adjustedDate + "\"}", request);
    }

    public List<Map<String, Object>> listAdjustments(UserPrincipal user, Long classId) {
        if ("parent".equals(user.roleCode())) {
            return repository.parentWeekView(user.userId(), classId, null);
        }
        return repository.listAdjustments(user.schoolId(), classId);
    }
}
