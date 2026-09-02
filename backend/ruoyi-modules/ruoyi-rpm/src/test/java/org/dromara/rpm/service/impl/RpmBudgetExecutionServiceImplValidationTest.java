package org.dromara.rpm.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.domain.RpmBudgetExecution;
import org.dromara.rpm.domain.bo.RpmBudgetExecutionBo;
import org.dromara.rpm.mapper.RpmBudgetExecutionMapper;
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
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmBudgetExecutionServiceImplValidationTest {

    private static final long PROJECT_ID = 490003L;

    @Mock
    private RpmBudgetExecutionMapper executionMapper;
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
}
