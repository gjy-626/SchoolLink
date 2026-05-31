package com.schoolparent.backend.common;

import com.schoolparent.backend.auth.UserPrincipal;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

public final class RoleGuard {

    private RoleGuard() {
    }

    public static void requireAny(UserPrincipal principal, String... roles) {
        Set<String> allowed = Arrays.stream(roles).collect(Collectors.toSet());
        if (!allowed.contains(principal.roleCode())) {
            throw BusinessException.forbidden("当前角色无权限执行该操作");
        }
    }

    public static void requireParent(UserPrincipal principal) {
        requireAny(principal, "parent");
    }

    public static void requireTeacherOrAdmin(UserPrincipal principal) {
        requireAny(principal, "school_admin", "homeroom_teacher", "subject_teacher");
    }

    public static void requireAdmin(UserPrincipal principal) {
        requireAny(principal, "school_admin");
    }
}
