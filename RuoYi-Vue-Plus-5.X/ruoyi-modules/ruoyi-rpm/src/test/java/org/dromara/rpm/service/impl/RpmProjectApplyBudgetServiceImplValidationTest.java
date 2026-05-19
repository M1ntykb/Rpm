package org.dromara.rpm.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectBudget;
import org.dromara.rpm.domain.bo.RpmProjectApplyBudgetLineSaveBo;
import org.dromara.rpm.domain.bo.RpmProjectApplyBudgetSaveBo;
import org.dromara.rpm.domain.vo.RpmProjectVo;
import org.dromara.rpm.mapper.RpmProjectBudgetItemMapper;
import org.dromara.rpm.mapper.RpmProjectBudgetMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.support.RpmApplyBudgetSubjectRules;
import org.dromara.rpm.service.support.RpmBudgetErrorMessages;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectApplyBudgetServiceImplValidationTest {

    private static final long PROJECT_ID = 88L;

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
    void saveApplyBudget_whenItemsEmpty_shouldThrow520231() {
        RpmProjectApplyBudgetSaveBo bo = new RpmProjectApplyBudgetSaveBo();
        bo.setProjectId(PROJECT_ID);
        bo.setItems(List.of());

        when(projectService.queryById(PROJECT_ID)).thenReturn(new RpmProjectVo());
        doNothing().when(projectService).ensureApplyBudgetWritable(PROJECT_ID);
        when(projectMapper.selectByIdForUpdate(PROJECT_ID)).thenReturn(new RpmProject());

        ServiceException ex = assertThrows(ServiceException.class, () -> applyBudgetService.saveApplyBudget(bo));

        assertEquals(RpmBudgetErrorMessages.CODE_APPLY_BUDGET_ITEMS_EMPTY, ex.getCode());
        verify(budgetMapper, never()).selectOne(any());
    }

    @Test
    void saveApplyBudget_whenLocked_shouldThrow520230() {
        RpmProjectApplyBudgetSaveBo bo = new RpmProjectApplyBudgetSaveBo();
        bo.setProjectId(PROJECT_ID);
        bo.setItems(fullTemplateLines());

        when(projectService.queryById(PROJECT_ID)).thenReturn(new RpmProjectVo());
        doNothing().when(projectService).ensureApplyBudgetWritable(PROJECT_ID);
        when(projectMapper.selectByIdForUpdate(PROJECT_ID)).thenReturn(new RpmProject());

        RpmProjectBudget locked = new RpmProjectBudget();
        locked.setBudgetId(1L);
        locked.setBudgetStatus("2");
        when(budgetMapper.selectOne(any())).thenReturn(locked);

        ServiceException ex = assertThrows(ServiceException.class, () -> applyBudgetService.saveApplyBudget(bo));

        assertEquals(RpmBudgetErrorMessages.CODE_APPLY_BUDGET_LOCKED, ex.getCode());
        verify(itemMapper, never()).delete(any());
    }

    private static List<RpmProjectApplyBudgetLineSaveBo> fullTemplateLines() {
        List<RpmProjectApplyBudgetLineSaveBo> lines = new ArrayList<>();
        int order = 0;
        for (String code : RpmApplyBudgetSubjectRules.TEMPLATE_SUBJECT_CODES) {
            RpmProjectApplyBudgetLineSaveBo line = new RpmProjectApplyBudgetLineSaveBo();
            line.setSubjectCode(code);
            line.setSubjectName(code);
            line.setAmount(BigDecimal.ZERO);
            line.setSortOrder(order++);
            lines.add(line);
        }
        return lines;
    }
}
