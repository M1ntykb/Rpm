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
import static org.junit.jupiter.api.Assertions.assertTrue;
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
        bo.setItems(fullFixedTemplateLines());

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

    @Test
    void saveApplyBudget_fullFixedSubjectsZeroOther_shouldPassValidation() {
        // 校验通过后会命中锁定预算（520230），证明 0 条 OTHER 的完整固定科目合法
        RpmProjectApplyBudgetSaveBo bo = new RpmProjectApplyBudgetSaveBo();
        bo.setProjectId(PROJECT_ID);
        bo.setItems(fullFixedTemplateLines());

        stubWritableProject();
        when(budgetMapper.selectOne(any())).thenReturn(lockedBudget());

        ServiceException ex = assertThrows(ServiceException.class, () -> applyBudgetService.saveApplyBudget(bo));

        assertEquals(RpmBudgetErrorMessages.CODE_APPLY_BUDGET_LOCKED, ex.getCode());
        verify(itemMapper, never()).delete(any());
    }

    @Test
    void saveApplyBudget_fixedPlusMultipleOther_shouldPassValidation() {
        List<RpmProjectApplyBudgetLineSaveBo> items = fullFixedTemplateLines();
        items.add(otherLine("D16_OTHER", "自定义A", items.size()));
        items.add(otherLine("D16_OTHER_2", "自定义B", items.size()));

        RpmProjectApplyBudgetSaveBo bo = new RpmProjectApplyBudgetSaveBo();
        bo.setProjectId(PROJECT_ID);
        bo.setItems(items);

        stubWritableProject();
        when(budgetMapper.selectOne(any())).thenReturn(lockedBudget());

        ServiceException ex = assertThrows(ServiceException.class, () -> applyBudgetService.saveApplyBudget(bo));

        assertEquals(RpmBudgetErrorMessages.CODE_APPLY_BUDGET_LOCKED, ex.getCode());
        verify(itemMapper, never()).delete(any());
    }

    @Test
    void saveApplyBudget_missingFixedSubject_shouldThrow520234() {
        List<RpmProjectApplyBudgetLineSaveBo> items = fullFixedTemplateLines();
        items.removeIf(line -> "D17".equals(line.getSubjectCode()));

        RpmProjectApplyBudgetSaveBo bo = new RpmProjectApplyBudgetSaveBo();
        bo.setProjectId(PROJECT_ID);
        bo.setItems(items);

        stubWritableProject();

        ServiceException ex = assertThrows(ServiceException.class, () -> applyBudgetService.saveApplyBudget(bo));

        assertEquals(RpmBudgetErrorMessages.CODE_APPLY_BUDGET_TEMPLATE_MISSING, ex.getCode());
        verify(budgetMapper, never()).selectOne(any());
    }

    @Test
    void saveApplyBudget_illegalSubjectCode_shouldThrow520207() {
        List<RpmProjectApplyBudgetLineSaveBo> items = fullFixedTemplateLines();
        items.add(otherLine("NOT_A_SUBJECT", "非法", items.size()));

        RpmProjectApplyBudgetSaveBo bo = new RpmProjectApplyBudgetSaveBo();
        bo.setProjectId(PROJECT_ID);
        bo.setItems(items);

        stubWritableProject();

        ServiceException ex = assertThrows(ServiceException.class, () -> applyBudgetService.saveApplyBudget(bo));

        assertEquals(RpmBudgetErrorMessages.CODE_ITEM_ILLEGAL_SUBJECT_CODE, ex.getCode());
        verify(budgetMapper, never()).selectOne(any());
    }

    @Test
    void saveApplyBudget_duplicateSubjectCode_shouldThrow520232() {
        List<RpmProjectApplyBudgetLineSaveBo> items = fullFixedTemplateLines();
        items.add(otherLine("D02", "重复材料", items.size()));

        RpmProjectApplyBudgetSaveBo bo = new RpmProjectApplyBudgetSaveBo();
        bo.setProjectId(PROJECT_ID);
        bo.setItems(items);

        stubWritableProject();

        ServiceException ex = assertThrows(ServiceException.class, () -> applyBudgetService.saveApplyBudget(bo));

        assertEquals(RpmBudgetErrorMessages.CODE_APPLY_BUDGET_DUPLICATE_SUBJECT, ex.getCode());
        verify(budgetMapper, never()).selectOne(any());
    }

    @Test
    void saveApplyBudget_onlyOtherWithoutFixed_shouldFail() {
        List<RpmProjectApplyBudgetLineSaveBo> items = new ArrayList<>();
        items.add(otherLine("D16_OTHER", "仅其他", 0));
        items.add(otherLine("D16_OTHER_2", "仅其他2", 1));

        RpmProjectApplyBudgetSaveBo bo = new RpmProjectApplyBudgetSaveBo();
        bo.setProjectId(PROJECT_ID);
        bo.setItems(items);

        stubWritableProject();

        ServiceException ex = assertThrows(ServiceException.class, () -> applyBudgetService.saveApplyBudget(bo));

        assertTrue(
            ex.getCode() == RpmBudgetErrorMessages.CODE_APPLY_BUDGET_TEMPLATE_MISSING
                || ex.getCode() == RpmBudgetErrorMessages.CODE_APPLY_BUDGET_TEMPLATE_INCOMPLETE);
        verify(budgetMapper, never()).selectOne(any());
    }

    private void stubWritableProject() {
        when(projectService.queryById(PROJECT_ID)).thenReturn(new RpmProjectVo());
        doNothing().when(projectService).ensureApplyBudgetWritable(PROJECT_ID);
        when(projectMapper.selectByIdForUpdate(PROJECT_ID)).thenReturn(new RpmProject());
    }

    private static RpmProjectBudget lockedBudget() {
        RpmProjectBudget locked = new RpmProjectBudget();
        locked.setBudgetId(1L);
        locked.setBudgetStatus("2");
        return locked;
    }

    private static List<RpmProjectApplyBudgetLineSaveBo> fullFixedTemplateLines() {
        List<RpmProjectApplyBudgetLineSaveBo> lines = new ArrayList<>();
        int order = 0;
        for (String code : RpmApplyBudgetSubjectRules.FIXED_TEMPLATE_SUBJECT_CODES) {
            RpmProjectApplyBudgetLineSaveBo line = new RpmProjectApplyBudgetLineSaveBo();
            line.setSubjectCode(code);
            line.setSubjectName(code);
            line.setAmount(BigDecimal.ZERO);
            line.setSortOrder(order++);
            lines.add(line);
        }
        return lines;
    }

    private static RpmProjectApplyBudgetLineSaveBo otherLine(String code, String name, int sortOrder) {
        RpmProjectApplyBudgetLineSaveBo line = new RpmProjectApplyBudgetLineSaveBo();
        line.setSubjectCode(code);
        line.setSubjectName(name);
        line.setAmount(BigDecimal.ZERO);
        line.setSortOrder(sortOrder);
        return line;
    }
}
