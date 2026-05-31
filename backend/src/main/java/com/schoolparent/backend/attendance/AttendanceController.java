package com.schoolparent.backend.attendance;

import com.schoolparent.backend.auth.AuthController;
import com.schoolparent.backend.auth.UserPrincipal;
import com.schoolparent.backend.common.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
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
@RequestMapping("/api/attendance")
public class AttendanceController {

    private final AttendanceService service;

    public AttendanceController(AttendanceService service) {
        this.service = service;
    }

    @GetMapping("/records")
    public ApiResponse<List<Map<String, Object>>> list(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) Long classId,
            @RequestParam(required = false) Long studentId
    ) {
        UserPrincipal user = AuthController.currentUser();
        return ApiResponse.ok(service.list(user, fromDate, toDate, classId, studentId));
    }

    @PostMapping("/records")
    public ApiResponse<Void> save(@RequestBody @Validated SaveAttendanceRequest request, HttpServletRequest servletRequest) {
        UserPrincipal user = AuthController.currentUser();
        service.saveRecord(user, request.classId(), request.studentId(), request.attendanceDate(), request.attendanceStatus(), request.remark(), servletRequest);
        return ApiResponse.ok("考勤记录已保存", null);
    }

    @PostMapping("/records/{id}/correct")
    public ApiResponse<Void> correct(
            @PathVariable Long id,
            @RequestBody @Validated CorrectAttendanceRequest request,
            HttpServletRequest servletRequest
    ) {
        UserPrincipal user = AuthController.currentUser();
        service.correctRecord(user, id, request.attendanceStatus(), request.correctedReason(), servletRequest);
        return ApiResponse.ok("考勤已更正", null);
    }

    public record SaveAttendanceRequest(
            @NotNull Long classId,
            @NotNull Long studentId,
            @NotNull LocalDate attendanceDate,
            @NotBlank String attendanceStatus,
            String remark
    ) {
    }

    public record CorrectAttendanceRequest(
            @NotBlank String attendanceStatus,
            @NotBlank String correctedReason
    ) {
    }
}
