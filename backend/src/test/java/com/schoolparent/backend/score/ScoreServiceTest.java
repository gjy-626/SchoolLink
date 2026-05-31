package com.schoolparent.backend.score;

import com.schoolparent.backend.audit.OperationLogService;
import com.schoolparent.backend.auth.UserPrincipal;
import com.schoolparent.backend.common.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ScoreServiceTest {

    @Mock
    private ScoreRepository repository;
    @Mock
    private OperationLogService operationLogService;

    private ScoreService service;

    @BeforeEach
    void setUp() {
        service = new ScoreService(repository, operationLogService);
    }

    @Test
    void createExam_parentShouldBeForbidden() {
        UserPrincipal parent = new UserPrincipal(10L, 1L, "parent", "家长A");
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.createExam(parent, 1L, "期中考", "语文", "2025-2026-1", java.time.LocalDate.now(), null));
        assertEquals("当前角色无权限执行该操作", ex.getMessage());
    }

    @Test
    void publishExam_whenNotExistsShouldThrowNotFound() {
        UserPrincipal admin = new UserPrincipal(1L, 1L, "school_admin", "管理员");
        when(repository.publishExam(999L, 1L)).thenReturn(0);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.publishExam(admin, 999L, null));
        assertEquals("考试不存在", ex.getMessage());
    }

    @Test
    void reviseScore_successShouldWriteAudit() {
        UserPrincipal teacher = new UserPrincipal(2L, 1L, "homeroom_teacher", "班主任");
        when(repository.updateScoreWithRevision(8L, 90D, "good", "修正", 2L)).thenReturn(1);
        service.reviseScore(teacher, 8L, 90D, "good", "修正", null);
        verify(repository).updateScoreWithRevision(8L, 90D, "good", "修正", 2L);
        verify(operationLogService).log(any(), any(), any(), any(), anyLong(), any(), any(), any());
    }
}
