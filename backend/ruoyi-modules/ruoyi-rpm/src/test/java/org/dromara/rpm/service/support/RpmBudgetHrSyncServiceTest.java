package org.dromara.rpm.service.support;

import org.dromara.common.core.service.UserService;
import org.dromara.rpm.config.RpmHrMasterProperties;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.vo.RpmBudgetHrLeaderStatusVo;
import org.dromara.rpm.domain.vo.RpmBudgetHrLeaderSyncResultVo;
import org.dromara.rpm.hr.RpmExternalHrMasterDataProvider;
import org.dromara.rpm.hr.RpmLocalHrMasterDataProvider;
import org.dromara.rpm.mapper.RpmProjectBudgetItemMapper;
import org.dromara.rpm.mapper.RpmProjectBudgetMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmBudgetHrSyncServiceTest {

    @Mock
    private RpmHrMasterProperties hrMasterProperties;
    @Mock
    private RpmLocalHrMasterDataProvider localProvider;
    @Mock
    private RpmExternalHrMasterDataProvider externalProvider;
    @Mock
    private RpmProjectMapper projectMapper;
    @Mock
    private RpmProjectBudgetMapper budgetMapper;
    @Mock
    private RpmProjectBudgetItemMapper budgetItemMapper;
    @Mock
    private UserService userService;

    @InjectMocks
    private RpmBudgetHrSyncService hrSyncService;

    @Test
    void queryLeaderStatus_localProvider_shouldMarkMatched() {
        when(hrMasterProperties.getProvider()).thenReturn("LOCAL");
        when(localProvider.providerType()).thenReturn(org.dromara.rpm.hr.RpmHrMasterDataProviderType.LOCAL);
        when(localProvider.isConfigured()).thenReturn(true);
        when(localProvider.isAvailable()).thenReturn(true);

        RpmProject project = new RpmProject();
        project.setProjectId(490003L);
        project.setLeaderUserId(103L);
        when(projectMapper.selectById(490003L)).thenReturn(project);

        org.dromara.rpm.hr.RpmHrLeaderSnapshot snapshot = new org.dromara.rpm.hr.RpmHrLeaderSnapshot();
        snapshot.setResolved(true);
        snapshot.setLeaderUserId(103L);
        snapshot.setLeaderNickName("负责人A");
        snapshot.setHintMessage("LOCAL");
        when(localProvider.resolveProjectLeader(project)).thenReturn(snapshot);
        when(userService.selectNicknameById(103L)).thenReturn("负责人A");

        RpmBudgetHrLeaderStatusVo status = hrSyncService.queryLeaderStatus(490003L);

        assertEquals("LOCAL", status.getProviderType());
        assertTrue(status.getLeaderMatched());
        assertEquals(103L, status.getHrLeaderUserId());
    }

    @Test
    void syncLeaderFromHr_whenAlreadyMatched_shouldNotUpdateProject() {
        when(hrMasterProperties.getProvider()).thenReturn("LOCAL");
        when(localProvider.isAvailable()).thenReturn(true);

        RpmProject project = new RpmProject();
        project.setProjectId(490003L);
        project.setLeaderUserId(103L);
        project.setUndertakingDeptId(100L);
        when(projectMapper.selectById(490003L)).thenReturn(project);

        org.dromara.rpm.hr.RpmHrLeaderSnapshot snapshot = new org.dromara.rpm.hr.RpmHrLeaderSnapshot();
        snapshot.setResolved(true);
        snapshot.setLeaderUserId(103L);
        snapshot.setUndertakingDeptId(100L);
        when(localProvider.resolveProjectLeader(project)).thenReturn(snapshot);

        RpmBudgetHrLeaderSyncResultVo result = hrSyncService.syncLeaderFromHr(490003L);

        assertFalse(result.getSynced());
        assertEquals(103L, result.getNewLeaderUserId());
        assertEquals(0, result.getDraftBudgetVersionsUpdated());
    }
}
