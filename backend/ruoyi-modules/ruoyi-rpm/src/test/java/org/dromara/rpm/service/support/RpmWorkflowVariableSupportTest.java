package org.dromara.rpm.service.support;

import org.dromara.common.core.service.DeptService;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.domain.RpmProject;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmWorkflowVariableSupportTest {

    @Mock
    private RpmSysUserDeptMasterHelper sysUserDeptMasterHelper;

    @InjectMocks
    private RpmWorkflowVariableSupport support;

    @Test
    void shouldNotDependOnDeptService() {
        boolean usesDeptService = Arrays.stream(RpmWorkflowVariableSupport.class.getDeclaredFields())
            .anyMatch(f -> DeptService.class.equals(f.getType()));
        assertFalse(usesDeptService, "putDeptRouteVars must not query dept leaders via DeptService (slave TX)");
    }

    @Test
    void putDeptRouteVars_shouldSkipWhenCurrentUserIsLeader() {
        when(sysUserDeptMasterHelper.selectDeptLeaderIdsById(20L)).thenReturn(List.of(8L, 9L));
        Map<String, Object> vars = new HashMap<>();
        try (MockedStatic<LoginHelper> login = mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::getUserId).thenReturn(9L);
            support.putDeptRouteVars(vars, 20L);
        }
        assertEquals(20L, vars.get(RpmWorkflowVariableSupport.VAR_UNDERTAKING_DEPT_ID));
        assertEquals("1", vars.get(RpmWorkflowVariableSupport.VAR_SKIP_DEPT_LEADER));
        verify(sysUserDeptMasterHelper).selectDeptLeaderIdsById(20L);
    }

    @Test
    void putDeptRouteVars_shouldNotSkipWhenCurrentUserIsNotLeader() {
        when(sysUserDeptMasterHelper.selectDeptLeaderIdsById(20L)).thenReturn(List.of(8L));
        Map<String, Object> vars = new HashMap<>();
        try (MockedStatic<LoginHelper> login = mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::getUserId).thenReturn(9L);
            RpmProject project = new RpmProject();
            project.setUndertakingDeptId(20L);
            support.putDeptRouteVars(vars, project);
        }
        assertEquals("0", vars.get(RpmWorkflowVariableSupport.VAR_SKIP_DEPT_LEADER));
        verify(sysUserDeptMasterHelper).selectDeptLeaderIdsById(20L);
    }

    @Test
    void putDeptRouteVars_shouldNotQueryLeadersWhenUserMissing() {
        Map<String, Object> vars = new HashMap<>();
        try (MockedStatic<LoginHelper> login = mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::getUserId).thenReturn(null);
            support.putDeptRouteVars(vars, 20L);
        }
        assertEquals("0", vars.get(RpmWorkflowVariableSupport.VAR_SKIP_DEPT_LEADER));
        verify(sysUserDeptMasterHelper, never()).selectDeptLeaderIdsById(20L);
    }
}
