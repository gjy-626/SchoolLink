package com.schoolparent.backend.report;

import com.schoolparent.backend.auth.UserPrincipal;
import com.schoolparent.backend.common.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock
    private ReportRepository repository;

    private ReportService service;

    @BeforeEach
    void setUp() {
        service = new ReportService(repository);
    }

    @Test
    void overview_parentForbidden() {
        UserPrincipal parent = new UserPrincipal(22L, 1L, "parent", "家长");
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.overview(parent, null, LocalDate.now().minusDays(7), LocalDate.now()));
        assertEquals("当前角色无权限执行该操作", ex.getMessage());
    }

    @Test
    void overview_adminSuccess() {
        UserPrincipal admin = new UserPrincipal(1L, 1L, "school_admin", "管理员");
        when(repository.overview(1L, null, null, null)).thenReturn(Map.of("noticeTotal", 10));
        Map<String, Object> data = service.overview(admin, null, null, null);
        assertEquals(10, data.get("noticeTotal"));
    }
}
