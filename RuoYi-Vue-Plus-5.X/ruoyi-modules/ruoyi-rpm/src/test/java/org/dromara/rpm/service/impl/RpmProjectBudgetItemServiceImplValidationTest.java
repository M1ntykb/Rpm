package org.dromara.rpm.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectBudget;
import org.dromara.rpm.domain.RpmProjectBudgetItem;
import org.dromara.rpm.domain.bo.RpmProjectBudgetItemBo;
import org.dromara.rpm.mapper.RpmProjectBudgetItemMapper;
import org.dromara.rpm.mapper.RpmProjectBudgetMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 预算明细单条保存规则：费用大类须走 applyTable（520201）。
 */
@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectBudgetItemServiceImplValidationTest {

    private static final long BUDGET_ID = 9001L;
    private static final long PROJECT_ID = 490003L;

    @Mock
    private RpmProjectBudgetItemMapper itemMapper;
    @Mock
    private RpmProjectBudgetMapper budgetMapper;
    @Mock
    private RpmProjectMapper projectMapper;
    @Mock
    private IRpmProjectService projectService;

    @InjectMocks
    private RpmProjectBudgetItemServiceImpl budgetItemService;

    @Test
    void insertByBo_whenExpenseParentSubject_shouldThrow520201() {
        stubBudgetInProgress();

        RpmProjectBudgetItemBo bo = new RpmProjectBudgetItemBo();
        bo.setBudgetId(BUDGET_ID);
        bo.setSubjectCode("D01");
        bo.setSubjectName("设备费");
        bo.setAmount(BigDecimal.TEN);

        ServiceException ex = assertThrows(ServiceException.class, () -> budgetItemService.insertByBo(bo));

        assertEquals(RpmBudgetErrorMessages.CODE_ITEM_PARENT_LINE_MUTATION, ex.getCode());
        verify(itemMapper, never()).insert(any(RpmProjectBudgetItem.class));
    }

    @Test
    void insertByBo_whenAmountNull_shouldThrow520202() {
        stubBudgetInProgress();

        RpmProjectBudgetItemBo bo = new RpmProjectBudgetItemBo();
        bo.setBudgetId(BUDGET_ID);
        bo.setSubjectCode("D02");
        bo.setSubjectName("材料费");
        bo.setAmount(null);

        ServiceException ex = assertThrows(ServiceException.class, () -> budgetItemService.insertByBo(bo));

        assertEquals(RpmBudgetErrorMessages.CODE_ITEM_AMOUNT_INVALID, ex.getCode());
        verify(itemMapper, never()).insert(any(RpmProjectBudgetItem.class));
    }

    private void stubBudgetInProgress() {
        RpmProjectBudget budget = new RpmProjectBudget();
        budget.setBudgetId(BUDGET_ID);
        budget.setProjectId(PROJECT_ID);
        budget.setBudgetStatus("0");
        when(budgetMapper.selectByIdForUpdate(BUDGET_ID)).thenReturn(budget);
        doNothing().when(projectService).ensureInProgress(PROJECT_ID);
        when(projectMapper.selectById(PROJECT_ID)).thenReturn(new RpmProject());
    }
}
