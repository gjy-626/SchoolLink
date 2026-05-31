package com.schoolparent.backend.schedule;

import com.schoolparent.backend.auth.AuthController;
import com.schoolparent.backend.auth.UserPrincipal;
import com.schoolparent.backend.common.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Validated
@RestController
@RequestMapping("/api/schedules")
public class ScheduleController {

    private final ScheduleService service;

    public ScheduleController(ScheduleService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<List<Map<String, Object>>> list(
            @RequestParam(required = false) Long classId,
            @RequestParam(required = false) Integer weekday
    ) {
        UserPrincipal user = AuthController.currentUser();
        return ApiResponse.ok(service.listSchedules(user, classId, weekday));
    }

    @PostMapping
    public ApiResponse<Void> save(@RequestBody @Validated SaveScheduleRequest request, HttpServletRequest servletRequest) {
        UserPrincipal user = AuthController.currentUser();
        service.saveSchedule(
                user,
                request.classId(),
                request.weekday(),
                request.periodNo(),
                request.subjectName(),
                request.teacherUserId(),
                request.startTime(),
                request.endTime(),
                servletRequest
        );
        return ApiResponse.ok("课程表已保存", null);
    }

    @GetMapping("/adjustments")
    public ApiResponse<List<Map<String, Object>>> adjustments(@RequestParam(required = false) Long classId) {
        UserPrincipal user = AuthController.currentUser();
        return ApiResponse.ok(service.listAdjustments(user, classId));
    }

    @PostMapping("/adjustments")
    public ApiResponse<Void> adjust(@RequestBody @Validated AdjustScheduleRequest request, HttpServletRequest servletRequest) {
        UserPrincipal user = AuthController.currentUser();
        service.adjustSchedule(
                user,
                request.classId(),
                request.scheduleId(),
                request.adjustedDate(),
                request.originalPeriodNo(),
                request.newPeriodNo(),
                request.originalSubjectName(),
                request.newSubjectName(),
                request.reason(),
                servletRequest
        );
        return ApiResponse.ok("调课通知已记录", null);
    }

    @GetMapping("/week-view")
    public ApiResponse<List<Map<String, Object>>> weekView(
            @RequestParam(required = false) Long classId,
            @RequestParam(required = false) Integer weekday
    ) {
        UserPrincipal user = AuthController.currentUser();
        return ApiResponse.ok(service.listSchedules(user, classId, weekday));
    }

    public record SaveScheduleRequest(
            @NotNull Long classId,
            @NotNull @Min(1) @Max(7) Integer weekday,
            @NotNull @Min(1) Integer periodNo,
            @NotBlank String subjectName,
            Long teacherUserId,
            String startTime,
            String endTime
    ) {
    }

    public record AdjustScheduleRequest(
            @NotNull Long classId,
            Long scheduleId,
            @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate adjustedDate,
            Integer originalPeriodNo,
            Integer newPeriodNo,
            String originalSubjectName,
            String newSubjectName,
            @NotBlank String reason
    ) {
    }
}
