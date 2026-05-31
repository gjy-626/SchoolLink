package com.schoolparent.backend.auth;

public record UserPrincipal(Long userId, Long schoolId, String roleCode, String realName) {
}
