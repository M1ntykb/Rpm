package org.dromara.rpm.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.domain.bo.RpmProjectApplyBudgetSaveBo;
import org.dromara.rpm.domain.vo.RpmProjectVo;
import org.dromara.rpm.mapper.RpmProjectBudgetItemMapper;
import org.dromara.rpm.mapper.RpmProjectBudgetMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.support.RpmApprovalErrorMessages;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectApplyBudgetServiceImplLockTest {

    @Mock
    private IRpmProjectService projectService;
    @Mock
    private RpmProjectMapper projectMapper;
    @Mock
    private RpmProjectBudgetMapper budgetMapper;
    @Mock
    private RpmProjectBudgetItemMapper itemMapper;

    @InjectMocks
    private RpmProjectApplyBudgetServiceImpl applyBudgetService;

    @Test
    void saveApplyBudget_missingProject_shouldUseLockedSelect() {
        long projectId = 88L;
        RpmProjectApplyBudgetSaveBo bo = new RpmProjectApplyBudgetSaveBo();
        bo.setProjectId(projectId);
        bo.setItems(List.of());

        when(projectService.queryById(projectId)).thenReturn(new RpmProjectVo());
        doNothing().when(projectService).ensureApplyBudgetWritable(projectId);
        when(projectMapper.selectByIdForUpdate(projectId)).thenReturn(null);

        ServiceException ex = assertThrows(ServiceException.class, () -> applyBudgetService.saveApplyBudget(bo));

        assertEquals(RpmApprovalErrorMessages.CODE_PROJECT_NOT_FOUND, ex.getCode());
        verify(projectMapper).selectByIdForUpdate(projectId);
    }
}
