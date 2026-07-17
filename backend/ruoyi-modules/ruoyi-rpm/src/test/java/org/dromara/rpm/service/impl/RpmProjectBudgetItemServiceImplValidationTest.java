package org.dromara.rpm.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectBudget;
import org.dromara.rpm.domain.RpmProjectBudgetItem;
import org.dromara.rpm.domain.bo.RpmProjectBudgetItemBatchSaveBo;
import org.dromara.rpm.domain.bo.RpmProjectBudgetItemBo;
import org.dromara.rpm.domain.bo.RpmProjectBudgetItemLineBatchBo;
import org.dromara.rpm.mapper.RpmProjectBudgetItemMapper;
import org.dromara.rpm.mapper.RpmProjectBudgetMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.support.RpmApplyBudgetSubjectRules;
import org.dromara.rpm.service.support.RpmBudgetErrorMessages;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 预算明细单条保存规则：费用大类须走 applyTable（520201）；
 * 整表保存支持动态 OTHER 族。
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

    @Test
    void saveApplyBudgetTable_withD16OtherAndOther2_shouldAcceptAndInsert() {
        stubBudgetInProgress();
        when(itemMapper.selectList(any()))
            .thenReturn(List.of())
            .thenReturn(List.of());
        when(itemMapper.insert(any(RpmProjectBudgetItem.class))).thenReturn(1);
        when(budgetMapper.updateById(any(RpmProjectBudget.class))).thenReturn(1);

        RpmProjectBudgetItemBatchSaveBo bo = new RpmProjectBudgetItemBatchSaveBo();
        bo.setBudgetId(BUDGET_ID);
        List<RpmProjectBudgetItemLineBatchBo> items = fixedTemplateLines();
        items.add(otherLine("D16_OTHER", "自定义A", "10000", items.size()));
        items.add(otherLine("D16_OTHER_2", "自定义B", "5000", items.size()));
        bo.setItems(items);

        assertTrue(budgetItemService.saveApplyBudgetTable(bo));

        ArgumentCaptor<RpmProjectBudgetItem> insertCaptor = ArgumentCaptor.forClass(RpmProjectBudgetItem.class);
        verify(itemMapper, atLeastOnce()).insert(insertCaptor.capture());
        Set<String> insertedCodes = insertCaptor.getAllValues().stream()
            .map(RpmProjectBudgetItem::getSubjectCode)
            .collect(Collectors.toSet());
        assertTrue(insertedCodes.contains("D16_OTHER"));
        assertTrue(insertedCodes.contains("D16_OTHER_2"));
        assertTrue(insertedCodes.contains("D17"));
        verify(itemMapper, never()).deleteByIds(any());
    }

    @Test
    void saveApplyBudgetTable_illegalOtherCode_shouldThrow520207() {
        stubBudgetInProgress();

        RpmProjectBudgetItemBatchSaveBo bo = new RpmProjectBudgetItemBatchSaveBo();
        bo.setBudgetId(BUDGET_ID);
        List<RpmProjectBudgetItemLineBatchBo> items = fixedTemplateLines();
        items.add(otherLine("D16_OTHER_01", "非法前导零", "100", items.size()));
        bo.setItems(items);

        ServiceException ex = assertThrows(ServiceException.class, () -> budgetItemService.saveApplyBudgetTable(bo));

        assertEquals(RpmBudgetErrorMessages.CODE_ITEM_ILLEGAL_SUBJECT_CODE, ex.getCode());
        verify(itemMapper, never()).insert(any(RpmProjectBudgetItem.class));
        verify(itemMapper, never()).selectList(any());
    }

    @Test
    void saveApplyBudgetTable_otherWithAmountButBlankName_shouldReject() {
        stubBudgetInProgress();

        RpmProjectBudgetItemBatchSaveBo bo = new RpmProjectBudgetItemBatchSaveBo();
        bo.setBudgetId(BUDGET_ID);
        List<RpmProjectBudgetItemLineBatchBo> items = fixedTemplateLines();
        items.add(otherLine("D16_OTHER", "  ", "10000", items.size()));
        bo.setItems(items);

        ServiceException ex = assertThrows(ServiceException.class, () -> budgetItemService.saveApplyBudgetTable(bo));

        assertTrue(ex.getMessage() != null && ex.getMessage().contains("费用项目名称"));
        verify(itemMapper, never()).insert(any(RpmProjectBudgetItem.class));
        verify(itemMapper, never()).selectList(any());
    }

    @Test
    void saveApplyBudgetTable_shouldDeleteExistingOtherNotInMerged() {
        stubBudgetInProgress();

        RpmProjectBudgetItem staleOther = new RpmProjectBudgetItem();
        staleOther.setItemId(501L);
        staleOther.setBudgetId(BUDGET_ID);
        staleOther.setSubjectCode("D16_OTHER");
        staleOther.setSubjectName("旧自定义");
        staleOther.setAmount(BigDecimal.TEN);

        when(itemMapper.selectList(any()))
            .thenReturn(List.of(staleOther))
            .thenReturn(List.of());
        when(itemMapper.insert(any(RpmProjectBudgetItem.class))).thenReturn(1);
        when(itemMapper.deleteByIds(any())).thenReturn(1);
        when(budgetMapper.updateById(any(RpmProjectBudget.class))).thenReturn(1);

        RpmProjectBudgetItemBatchSaveBo bo = new RpmProjectBudgetItemBatchSaveBo();
        bo.setBudgetId(BUDGET_ID);
        bo.setItems(fixedTemplateLines());

        assertTrue(budgetItemService.saveApplyBudgetTable(bo));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Collection<Long>> deleteCaptor = ArgumentCaptor.forClass(Collection.class);
        verify(itemMapper, times(1)).deleteByIds(deleteCaptor.capture());
        assertTrue(deleteCaptor.getValue().contains(501L));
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

    private static List<RpmProjectBudgetItemLineBatchBo> fixedTemplateLines() {
        List<RpmProjectBudgetItemLineBatchBo> lines = new ArrayList<>();
        for (RpmApplyBudgetSubjectRules.TemplateRow tr : RpmApplyBudgetSubjectRules.defaultTemplateRows()) {
            RpmProjectBudgetItemLineBatchBo line = new RpmProjectBudgetItemLineBatchBo();
            line.setSubjectCode(tr.code());
            line.setSubjectName(tr.name());
            line.setAmount(BigDecimal.ZERO);
            line.setSortOrder(tr.sort());
            lines.add(line);
        }
        return lines;
    }

    private static RpmProjectBudgetItemLineBatchBo otherLine(String code, String name, String amount, int sort) {
        RpmProjectBudgetItemLineBatchBo line = new RpmProjectBudgetItemLineBatchBo();
        line.setSubjectCode(code);
        line.setSubjectName(name);
        line.setAmount(new BigDecimal(amount));
        line.setSortOrder(sort);
        return line;
    }
}
