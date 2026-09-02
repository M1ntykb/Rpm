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
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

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
}
