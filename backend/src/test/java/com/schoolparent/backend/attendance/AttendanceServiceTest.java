package com.schoolparent.backend.attendance;

import com.schoolparent.backend.audit.OperationLogService;
import com.schoolparent.backend.auth.UserPrincipal;
import com.schoolparent.backend.common.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AttendanceServiceTest {

    @Mock
    private AttendanceRepository repository;
    @Mock
    private OperationLogService operationLogService;

    private AttendanceService service;

    @BeforeEach
    void setUp() {
        service = new AttendanceService(repository, operationLogService);
    }

    @Test
    void saveRecord_parentForbidden() {
        UserPrincipal parent = new UserPrincipal(10L, 1L, "parent", "家长");
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.saveRecord(parent, 1L, 2L, LocalDate.now(), "late", "迟到", null));
        assertEquals("当前角色无权限执行该操作", ex.getMessage());
    }

    @Test
    void correctRecord_notFound() {
        UserPrincipal teacher = new UserPrincipal(11L, 1L, "homeroom_teacher", "班主任");
        when(repository.correct(99L, "present", "更正", 11L)).thenReturn(0);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.correctRecord(teacher, 99L, "present", "更正", null));
        assertEquals("考勤记录不存在", ex.getMessage());
    }
}
