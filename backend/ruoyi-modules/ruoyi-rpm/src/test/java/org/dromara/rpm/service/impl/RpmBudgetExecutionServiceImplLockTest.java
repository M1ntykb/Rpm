package org.dromara.rpm.service.impl;

import org.dromara.common.core.exception.ServiceException;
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
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmBudgetExecutionServiceImplLockTest {

    @Mock
    private RpmBudgetExecutionMapper executionMapper;
    @Mock
    private RpmInvoiceRecordMapper invoiceMapper;
    @Mock
    private RpmProjectBudgetItemMapper budgetItemMapper;
    @Mock
    private RpmProjectBudgetMapper budgetMapper;
    @Mock
    private IRpmProjectService projectService;
    @Mock
    private org.dromara.rpm.service.support.RpmBizChangeAuditSupport bizChangeAuditSupport;

    @InjectMocks
    private RpmBudgetExecutionServiceImpl executionService;

    @Test
    void updateByBo_missingExecution_shouldUseLockedSelect() {
        RpmBudgetExecutionBo bo = new RpmBudgetExecutionBo();
        bo.setExecutionId(19L);
        when(executionMapper.selectByIdForUpdate(19L)).thenReturn(null);

        ServiceException ex = assertThrows(ServiceException.class, () -> executionService.updateByBo(bo));

        assertEquals(RpmBudgetErrorMessages.CODE_EXECUTION_NOT_FOUND, ex.getCode());
        verify(executionMapper).selectByIdForUpdate(19L);
    }
}
