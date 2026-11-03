package org.dromara.rpm.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.service.support.RpmApplyConfigErrorMessages;
import org.dromara.rpm.domain.RpmApplyPlan;
import org.dromara.rpm.domain.bo.RpmApplyPlanBo;
import org.dromara.rpm.mapper.RpmApplyPlanMapper;
import org.dromara.rpm.mapper.RpmProjectApplyMapper;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmApplyPlanServiceImplLockTest {

    @Mock
    private RpmApplyPlanMapper applyPlanMapper;
    @Mock
    private RpmProjectApplyMapper projectApplyMapper;

    @InjectMocks
    private RpmApplyPlanServiceImpl applyPlanService;

    @Test
    void updateByBo_missingPlan_shouldUseLockedSelect() {
        RpmApplyPlanBo bo = new RpmApplyPlanBo();
        bo.setPlanId(9L);
        when(applyPlanMapper.selectByIdForUpdate(9L)).thenReturn(null);

        ServiceException ex = assertThrows(ServiceException.class, () -> applyPlanService.updateByBo(bo));

        assertEquals(RpmApplyConfigErrorMessages.CODE_PLAN_NOT_FOUND, ex.getCode());
        verify(applyPlanMapper).selectByIdForUpdate(9L);
    }

    @Test
    void insertByBo_ignoresClientPublishedStatusAndAuditFields() {
        when(applyPlanMapper.insert(any(RpmApplyPlan.class))).thenReturn(1);

        RpmApplyPlanBo bo = new RpmApplyPlanBo();
        bo.setPlanName("本机验证计划");
        bo.setPlanStatus("1");
        bo.setPublishTime(new Date(0L));
        bo.setCreateBy(987654321L);
        bo.setCreateDept(876543210L);
        bo.setCreateTime(new Date(0L));

        applyPlanService.insertByBo(bo);

        ArgumentCaptor<RpmApplyPlan> saved = ArgumentCaptor.forClass(RpmApplyPlan.class);
        verify(applyPlanMapper).insert(saved.capture());
        assertEquals("0", saved.getValue().getPlanStatus());
        assertNull(saved.getValue().getPublishTime());
        assertNull(saved.getValue().getCreateBy());
        assertNull(saved.getValue().getCreateDept());
        assertNull(saved.getValue().getCreateTime());
    }

    @Test
    void publishPlan_illegalStatus_shouldUseLockedSelect() {
        RpmApplyPlan plan = new RpmApplyPlan();
        plan.setPlanId(3L);
        plan.setPlanStatus("2");
        when(applyPlanMapper.selectByIdForUpdate(3L)).thenReturn(plan);

        ServiceException ex = assertThrows(ServiceException.class, () -> applyPlanService.publishPlan(3L));

        assertEquals(RpmApplyConfigErrorMessages.CODE_PLAN_PUBLISH_STATUS_INVALID, ex.getCode());
        verify(applyPlanMapper).selectByIdForUpdate(3L);
    }
}
