package org.dromara.rpm.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.domain.RpmProjectMilestone;
import org.dromara.rpm.domain.bo.RpmProjectMilestoneBo;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectMilestoneMapper;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.support.RpmMilestoneErrorMessages;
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
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectMilestoneServiceImplValidationTest {

    private static final long PROJECT_ID = 490003L;

    @Mock
    private RpmProjectMilestoneMapper milestoneMapper;
    @Mock
    private RpmProjectMapper projectMapper;
    @Mock
    private IRpmProjectService projectService;
    @Mock
    private org.dromara.rpm.service.support.RpmBizChangeAuditSupport bizChangeAuditSupport;

    @InjectMocks
    private RpmProjectMilestoneServiceImpl milestoneService;

    @Test
    void insertByBo_whenStatusInvalid_shouldThrow520304() {
        doNothing().when(projectService).ensureInProgress(PROJECT_ID);

        RpmProjectMilestoneBo bo = new RpmProjectMilestoneBo();
        bo.setProjectId(PROJECT_ID);
        bo.setMilestoneName("smoke-ms");
        bo.setMilestoneStatus("9");

        ServiceException ex = assertThrows(ServiceException.class, () -> milestoneService.insertByBo(bo));

        assertEquals(RpmMilestoneErrorMessages.CODE_STATUS_INVALID, ex.getCode());
        verify(milestoneMapper, never()).insert(any(RpmProjectMilestone.class));
    }

    @Test
    void insertByBo_ignoresClientAuditFields() {
        doNothing().when(projectService).ensureInProgress(PROJECT_ID);
        when(milestoneMapper.insert(any(RpmProjectMilestone.class))).thenReturn(1);

        RpmProjectMilestoneBo bo = new RpmProjectMilestoneBo();
        bo.setProjectId(PROJECT_ID);
        bo.setMilestoneName("smoke-ms");
        bo.setMilestoneStatus("0");
        bo.setCreateBy(987654321L);
        bo.setCreateDept(876543210L);
        bo.setCreateTime(new Date(0L));

        milestoneService.insertByBo(bo);

        ArgumentCaptor<RpmProjectMilestone> saved = ArgumentCaptor.forClass(RpmProjectMilestone.class);
        verify(milestoneMapper).insert(saved.capture());
        assertNull(saved.getValue().getCreateBy());
        assertNull(saved.getValue().getCreateDept());
        assertNull(saved.getValue().getCreateTime());
    }

    @Test
    void updateByBo_whenPredecessorNotCompleted_shouldThrow520308() {
        long milestoneId = 1001L;
        long predecessorId = 1000L;
        doNothing().when(projectService).ensureInProgress(PROJECT_ID);

        RpmProjectMilestone exist = new RpmProjectMilestone();
        exist.setMilestoneId(milestoneId);
        exist.setProjectId(PROJECT_ID);
        exist.setMilestoneName("后续节点");
        exist.setMilestoneStatus("0");

        RpmProjectMilestone predecessor = new RpmProjectMilestone();
        predecessor.setMilestoneId(predecessorId);
        predecessor.setProjectId(PROJECT_ID);
        predecessor.setMilestoneName("前置节点");
        predecessor.setMilestoneStatus("0");

        when(milestoneMapper.selectById(milestoneId)).thenReturn(exist);
        when(milestoneMapper.selectById(predecessorId)).thenReturn(predecessor);

        RpmProjectMilestoneBo bo = new RpmProjectMilestoneBo();
        bo.setMilestoneId(milestoneId);
        bo.setProjectId(PROJECT_ID);
        bo.setMilestoneName("后续节点");
        bo.setPredecessorId(predecessorId);
        bo.setMilestoneStatus("2");
        bo.setActualDate(new Date());

        ServiceException ex = assertThrows(ServiceException.class, () -> milestoneService.updateByBo(bo));

        assertEquals(RpmMilestoneErrorMessages.CODE_PREDECESSOR_NOT_COMPLETED, ex.getCode());
        verify(milestoneMapper, never()).updateById(any(RpmProjectMilestone.class));
    }
}
