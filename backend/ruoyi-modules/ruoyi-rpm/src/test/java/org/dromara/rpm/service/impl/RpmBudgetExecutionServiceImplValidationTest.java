package org.dromara.rpm.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.domain.RpmBudgetExecution;
import org.dromara.rpm.domain.RpmInvoiceRecord;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectBudget;
import org.dromara.rpm.domain.RpmProjectBudgetItem;
import org.dromara.rpm.domain.bo.RpmBudgetExecutionBo;
import org.dromara.rpm.mapper.RpmBudgetExecutionMapper;
import org.dromara.rpm.mapper.RpmInvoiceRecordMapper;
import org.dromara.rpm.mapper.RpmProjectBudgetItemMapper;
import org.dromara.rpm.mapper.RpmProjectBudgetMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.support.RpmBudgetErrorMessages;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmBudgetExecutionServiceImplValidationTest {

    private static final long PROJECT_ID = 490003L;
    private static final long OTHER_PROJECT_ID = 490004L;
    private static final long ITEM_A = 11L;
    private static final long ITEM_B = 22L;
    private static final long BUDGET_ID = 8L;
    private static final long EXECUTION_ID = 7L;
    private static final long INVOICE_ID = 999999999999999L;

    @Mock
    private RpmBudgetExecutionMapper executionMapper;
    @Mock
    private RpmInvoiceRecordMapper invoiceMapper;
    @Mock
    private RpmProjectBudgetItemMapper budgetItemMapper;
    @Mock
    private RpmProjectBudgetMapper budgetMapper;
    @Mock
    private RpmProjectMapper projectMapper;
    @Mock
    private IRpmProjectService projectService;
    @Mock
    private org.dromara.rpm.service.support.RpmBizChangeAuditSupport bizChangeAuditSupport;

    @InjectMocks
    private RpmBudgetExecutionServiceImpl executionService;

    @Test
    void insertByBo_whenAmountZero_shouldThrow520212() {
        RpmBudgetExecutionBo bo = new RpmBudgetExecutionBo();
        bo.setProjectId(PROJECT_ID);
        bo.setAmount(BigDecimal.ZERO);
        bo.setOccurDate(new Date());

        ServiceException ex = assertThrows(ServiceException.class, () -> executionService.insertByBo(bo));

        assertEquals(RpmBudgetErrorMessages.CODE_EXECUTION_AMOUNT_INVALID, ex.getCode());
        verify(projectService, never()).ensureInProgressOrCompleted(any());
        verify(executionMapper, never()).insert(any(RpmBudgetExecution.class));
    }

    @Test
    void insertByBo_ignoresClientAuditFields() {
        RpmBudgetExecutionBo bo = baseBo(new BigDecimal("40"));
        bo.setCreateBy(987654321L);
        bo.setCreateDept(876543210L);
        bo.setCreateTime(new Date(0L));
        bo.setUpdateBy(1L);
        bo.setUpdateTime(new Date(0L));
        when(projectMapper.selectById(PROJECT_ID)).thenReturn(project());
        when(executionMapper.insert(any(RpmBudgetExecution.class))).thenReturn(1);

        executionService.insertByBo(bo);

        ArgumentCaptor<RpmBudgetExecution> saved = ArgumentCaptor.forClass(RpmBudgetExecution.class);
        verify(executionMapper).insert(saved.capture());
        assertNull(saved.getValue().getCreateBy());
        assertNull(saved.getValue().getCreateDept());
        assertNull(saved.getValue().getCreateTime());
        assertNull(saved.getValue().getUpdateBy());
        assertNull(saved.getValue().getUpdateTime());
    }

    @Test
    void insertByBo_whenInvoiceMissing_shouldThrow520217() {
        RpmBudgetExecutionBo bo = baseBo(new BigDecimal("99"));
        bo.setBudgetItemId(ITEM_A);
        bo.setInvoiceRecordId(INVOICE_ID);
        when(projectMapper.selectById(PROJECT_ID)).thenReturn(project());
        when(invoiceMapper.selectByIdForUpdate(INVOICE_ID)).thenReturn(null);

        ServiceException ex = assertThrows(ServiceException.class, () -> executionService.insertByBo(bo));

        assertEquals(RpmBudgetErrorMessages.CODE_EXECUTION_INVOICE_NOT_IN_PROJECT, ex.getCode());
        verify(executionMapper, never()).insert(any(RpmBudgetExecution.class));
    }

    @Test
    void insertByBo_whenInvoiceBelongsToAnotherProject_shouldThrow520217() {
        RpmBudgetExecutionBo bo = baseBo(new BigDecimal("40"));
        bo.setInvoiceRecordId(INVOICE_ID);
        RpmInvoiceRecord invoice = new RpmInvoiceRecord();
        invoice.setInvoiceId(INVOICE_ID);
        invoice.setProjectId(OTHER_PROJECT_ID);
        when(projectMapper.selectById(PROJECT_ID)).thenReturn(project());
        when(invoiceMapper.selectByIdForUpdate(INVOICE_ID)).thenReturn(invoice);

        ServiceException ex = assertThrows(ServiceException.class, () -> executionService.insertByBo(bo));

        assertEquals(RpmBudgetErrorMessages.CODE_EXECUTION_INVOICE_NOT_IN_PROJECT, ex.getCode());
        verify(executionMapper, never()).insert(any(RpmBudgetExecution.class));
    }

    @Test
    void insertByBo_whenRealInvoiceExceedsItemBalance_shouldThrow520216() {
        RpmBudgetExecutionBo bo = baseBo(new BigDecimal("99"));
        bo.setBudgetItemId(ITEM_A);
        bo.setInvoiceRecordId(INVOICE_ID);
        stubItem(ITEM_A, new BigDecimal("50"), BigDecimal.ZERO);
        when(invoiceMapper.selectByIdForUpdate(INVOICE_ID)).thenReturn(invoiceOnProject());

        ServiceException ex = assertThrows(ServiceException.class, () -> executionService.insertByBo(bo));

        assertEquals(RpmBudgetErrorMessages.CODE_EXECUTION_ITEM_BALANCE_EXCEEDED, ex.getCode());
        verify(executionMapper, never()).insert(any(RpmBudgetExecution.class));
    }

    @Test
    void updateByBo_whenMovingOntoItemThatCannotHoldBothAmounts_shouldThrow520216() {
        RpmBudgetExecution existing = execution(ITEM_A, new BigDecimal("40"));
        RpmBudgetExecutionBo bo = baseBo(new BigDecimal("40"));
        bo.setExecutionId(EXECUTION_ID);
        bo.setBudgetItemId(ITEM_B);
        when(executionMapper.selectByIdForUpdate(EXECUTION_ID)).thenReturn(existing);
        when(projectMapper.selectById(PROJECT_ID)).thenReturn(project());
        stubItem(ITEM_B, new BigDecimal("50"), new BigDecimal("45"));

        ServiceException ex = assertThrows(ServiceException.class, () -> executionService.updateByBo(bo));

        assertEquals(RpmBudgetErrorMessages.CODE_EXECUTION_ITEM_BALANCE_EXCEEDED, ex.getCode());
        verify(executionMapper, never()).updateById(any(RpmBudgetExecution.class));
    }

    @Test
    void updateByBo_whenSameItemAmountStillWithinBalance_shouldKeepServerAuditFieldsEmpty() {
        RpmBudgetExecution existing = execution(ITEM_B, new BigDecimal("40"));
        RpmBudgetExecutionBo bo = baseBo(new BigDecimal("10"));
        bo.setExecutionId(EXECUTION_ID);
        bo.setBudgetItemId(ITEM_B);
        bo.setCreateBy(987654321L);
        bo.setCreateDept(876543210L);
        bo.setCreateTime(new Date(0L));
        when(executionMapper.selectByIdForUpdate(EXECUTION_ID)).thenReturn(existing);
        when(projectMapper.selectById(PROJECT_ID)).thenReturn(project());
        stubItem(ITEM_B, new BigDecimal("50"), new BigDecimal("40"));
        when(executionMapper.updateById(any(RpmBudgetExecution.class))).thenReturn(1);
        when(executionMapper.selectById(EXECUTION_ID)).thenReturn(existing);

        executionService.updateByBo(bo);

        ArgumentCaptor<RpmBudgetExecution> saved = ArgumentCaptor.forClass(RpmBudgetExecution.class);
        verify(executionMapper).updateById(saved.capture());
        assertNull(saved.getValue().getCreateBy());
        assertNull(saved.getValue().getCreateDept());
        assertNull(saved.getValue().getCreateTime());
    }

    private void stubItem(long itemId, BigDecimal limit, BigDecimal currentSum) {
        RpmProjectBudgetItem item = new RpmProjectBudgetItem();
        item.setItemId(itemId);
        item.setBudgetId(BUDGET_ID);
        item.setAmount(limit);
        RpmProjectBudget budget = new RpmProjectBudget();
        budget.setBudgetId(BUDGET_ID);
        budget.setProjectId(PROJECT_ID);
        when(projectMapper.selectById(PROJECT_ID)).thenReturn(project());
        when(budgetItemMapper.selectByIdForUpdate(itemId)).thenReturn(item);
        when(budgetMapper.selectByIdForUpdate(BUDGET_ID)).thenReturn(budget);
        when(executionMapper.selectObjs(any())).thenReturn(List.of(currentSum));
    }

    private static RpmBudgetExecutionBo baseBo(BigDecimal amount) {
        RpmBudgetExecutionBo bo = new RpmBudgetExecutionBo();
        bo.setProjectId(PROJECT_ID);
        bo.setAmount(amount);
        bo.setOccurDate(new Date());
        return bo;
    }

    private static RpmProject project() {
        RpmProject project = new RpmProject();
        project.setProjectId(PROJECT_ID);
        return project;
    }

    private static RpmInvoiceRecord invoiceOnProject() {
        RpmInvoiceRecord invoice = new RpmInvoiceRecord();
        invoice.setInvoiceId(INVOICE_ID);
        invoice.setProjectId(PROJECT_ID);
        return invoice;
    }

    private static RpmBudgetExecution execution(long itemId, BigDecimal amount) {
        RpmBudgetExecution execution = new RpmBudgetExecution();
        execution.setExecutionId(EXECUTION_ID);
        execution.setProjectId(PROJECT_ID);
        execution.setBudgetItemId(itemId);
        execution.setAmount(amount);
        return execution;
    }
}
