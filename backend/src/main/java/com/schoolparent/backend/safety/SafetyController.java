package com.schoolparent.backend.safety;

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

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Validated
@RestController
@RequestMapping("/api/safety")
public class SafetyController {

    private final SafetyService service;

    public SafetyController(SafetyService service) {
        this.service = service;
    }

    @GetMapping("/incidents")
    public ApiResponse<List<Map<String, Object>>> list(@RequestParam(required = false) String handlingStatus) {
        UserPrincipal user = AuthController.currentUser();
        return ApiResponse.ok(service.list(user, handlingStatus));
    }

    @PostMapping("/incidents")
    public ApiResponse<Map<String, Object>> create(
            @RequestBody @Validated CreateIncidentRequest request,
            HttpServletRequest servletRequest
    ) {
        UserPrincipal user = AuthController.currentUser();
        return ApiResponse.ok("安全事件已上报", service.createIncident(
                user,
                request.classId(),
                request.studentId(),
                request.incidentLevel(),
                request.incidentType(),
                request.incidentTitle(),
                request.incidentDetail(),
                request.occurrenceTime(),
                servletRequest
        ));
    }

    @PostMapping("/incidents/{incidentId}/close")
    public ApiResponse<Void> close(
            @PathVariable Long incidentId,
            @RequestBody @Validated CloseIncidentRequest request,
            HttpServletRequest servletRequest
    ) {
        UserPrincipal user = AuthController.currentUser();
        service.closeIncident(user, incidentId, request.handlingResult(), servletRequest);
        return ApiResponse.ok("安全事件已归档", null);
    }

    public record CreateIncidentRequest(
            Long classId,
            Long studentId,
            @NotBlank String incidentLevel,
            @NotBlank String incidentType,
            @NotBlank String incidentTitle,
            @NotBlank String incidentDetail,
            @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime occurrenceTime
    ) {
    }

    public record CloseIncidentRequest(
            @NotBlank String handlingResult
    ) {
    }
}
