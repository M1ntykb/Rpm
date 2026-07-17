package org.dromara.rpm.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.domain.bo.RpmProjectBudgetBo;
import org.dromara.rpm.domain.bo.RpmProjectBudgetItemBo;
import org.dromara.rpm.mapper.RpmBudgetExecutionMapper;
import org.dromara.rpm.mapper.RpmProjectBudgetItemMapper;
import org.dromara.rpm.mapper.RpmProjectBudgetMapper;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.support.RpmBudgetErrorMessages;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectBudgetLockTest {

    @Mock
    private RpmProjectBudgetMapper budgetMapper;
    @Mock
    private RpmProjectBudgetItemMapper itemMapper;
    @Mock
    private RpmBudgetExecutionMapper executionMapper;
    @Mock
    private IRpmProjectService projectService;

    @InjectMocks
    private RpmProjectBudgetServiceImpl budgetService;

    @InjectMocks
    private RpmProjectBudgetItemServiceImpl budgetItemService;

    @Test
    void updateBudget_missing_shouldUseLockedSelect() {
        RpmProjectBudgetBo bo = new RpmProjectBudgetBo();
        bo.setBudgetId(12L);
        when(budgetMapper.selectByIdForUpdate(12L)).thenReturn(null);

        ServiceException ex = assertThrows(ServiceException.class, () -> budgetService.updateByBo(bo));

        assertEquals(RpmBudgetErrorMessages.CODE_BUDGET_NOT_FOUND, ex.getCode());
        verify(budgetMapper).selectByIdForUpdate(12L);
    }

    @Test
    void updateBudgetItem_missing_shouldUseLockedSelect() {
        RpmProjectBudgetItemBo bo = new RpmProjectBudgetItemBo();
        bo.setItemId(18L);
        bo.setAmount(BigDecimal.ONE);
        bo.setSubjectName("x");
        when(itemMapper.selectByIdForUpdate(18L)).thenReturn(null);

        ServiceException ex = assertThrows(ServiceException.class, () -> budgetItemService.updateByBo(bo));

        assertEquals(RpmBudgetErrorMessages.CODE_ITEM_NOT_FOUND, ex.getCode());
        assertEquals(RpmBudgetErrorMessages.ITEM_NOT_FOUND, ex.getMessage());
        verify(itemMapper).selectByIdForUpdate(18L);
    }
}
