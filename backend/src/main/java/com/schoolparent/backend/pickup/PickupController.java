package com.schoolparent.backend.pickup;

import com.schoolparent.backend.auth.AuthController;
import com.schoolparent.backend.auth.UserPrincipal;
import com.schoolparent.backend.common.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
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

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Validated
@RestController
@RequestMapping("/api/pickup")
public class PickupController {

    private final PickupService service;

    public PickupController(PickupService service) {
        this.service = service;
    }

    @PostMapping("/contacts")
    public ApiResponse<Void> saveContact(@RequestBody @Validated SaveContactRequest request, HttpServletRequest servletRequest) {
        UserPrincipal user = AuthController.currentUser();
        service.saveContact(
                user,
                request.studentId(),
                request.contactName(),
                request.contactMobile(),
                request.relationType(),
                request.authorized(),
                request.temporary(),
                request.validFrom(),
                request.validTo(),
                servletRequest
        );
        return ApiResponse.ok("接送人已保存", null);
    }

    @GetMapping("/contacts")
    public ApiResponse<List<Map<String, Object>>> listContacts(@RequestParam Long studentId) {
        UserPrincipal user = AuthController.currentUser();
        return ApiResponse.ok(service.listContacts(user, studentId));
    }

    @PostMapping("/records")
    public ApiResponse<Void> saveRecord(@RequestBody @Validated SaveRecordRequest request, HttpServletRequest servletRequest) {
        UserPrincipal user = AuthController.currentUser();
        service.saveRecord(user, request.studentId(), request.pickupType(), request.pickupContactId(), request.note(), servletRequest);
        return ApiResponse.ok("接送记录已保存", null);
    }

    @GetMapping("/records")
    public ApiResponse<List<Map<String, Object>>> listRecords(@RequestParam(required = false) Long studentId) {
        UserPrincipal user = AuthController.currentUser();
        return ApiResponse.ok(service.listRecords(user, studentId));
    }

    public record SaveContactRequest(
            @NotNull Long studentId,
            @NotBlank String contactName,
            @NotBlank String contactMobile,
            @NotBlank String relationType,
            @NotNull Boolean authorized,
            @NotNull Boolean temporary,
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime validFrom,
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime validTo
    ) {
    }

    public record SaveRecordRequest(
            @NotNull Long studentId,
            @NotBlank String pickupType,
            Long pickupContactId,
            String note
    ) {
    }
}
