package com.schoolparent.backend.auth;

import com.schoolparent.backend.common.ApiResponse;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Validated
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ApiResponse<Map<String, Object>> register(@RequestBody @Validated RegisterRequest request) {
        return ApiResponse.ok("注册成功", authService.register(
                request.realName(),
                request.mobile(),
                request.password(),
                request.roleCode()
        ));
    }

    @PostMapping("/login")
    public ApiResponse<Map<String, Object>> login(@RequestBody @Validated LoginRequest request) {
        return ApiResponse.ok("登录成功", authService.login(request.mobile(), request.password()));
    }

    @GetMapping("/me")
    public ApiResponse<Map<String, Object>> me() {
        UserPrincipal principal = currentUser();
        return ApiResponse.ok(Map.of(
                "userId", principal.userId(),
                "schoolId", principal.schoolId(),
                "roleCode", principal.roleCode(),
                "realName", principal.realName()
        ));
    }

    public static UserPrincipal currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            throw new IllegalArgumentException("未登录或登录已过期");
        }
        return principal;
    }

    public record RegisterRequest(
            @NotBlank String realName,
            @NotBlank @Pattern(regexp = "^1\\d{10}$", message = "手机号格式错误") String mobile,
            @NotBlank @Size(min = 6, message = "密码至少6位") String password,
            @NotBlank String roleCode
    ) {
    }

    public record LoginRequest(
            @NotBlank @Pattern(regexp = "^1\\d{10}$", message = "手机号格式错误") String mobile,
            @NotBlank String password
    ) {
    }
}
