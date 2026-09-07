package org.dromara.rpm.service.support;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.constant.RpmWorkflowOutboxEntityType;
import org.dromara.rpm.mapper.RpmProjectAcceptanceMapper;
import org.dromara.rpm.mapper.RpmProjectChangeMapper;
import org.dromara.rpm.mapper.RpmProjectClosureRequestMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectStatusRequestMapper;
import org.dromara.rpm.mapper.RpmProjectTerminateMapper;
import org.dromara.rpm.mapper.RpmProjectUpgradeMapper;
import org.dromara.rpm.support.RpmMybatisPlusLambdaTestSupport;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmWorkflowOutboxWriteBackTest {

    @Mock
    private RpmProjectMapper projectMapper;
    @Mock
    private RpmProjectClosureRequestMapper closureRequestMapper;
    @Mock
    private RpmProjectStatusRequestMapper statusRequestMapper;
    @Mock
    private RpmProjectChangeMapper changeMapper;
    @Mock
    private RpmProjectAcceptanceMapper acceptanceMapper;
    @Mock
    private RpmProjectTerminateMapper terminateMapper;
    @Mock
    private RpmProjectUpgradeMapper upgradeMapper;

    private RpmWorkflowOutboxWriteBack writeBack;

    @BeforeAll
    static void initLambdaCache() {
        RpmMybatisPlusLambdaTestSupport.init(RpmProject.class);
    }

    @BeforeEach
    void setUp() {
        writeBack = new RpmWorkflowOutboxWriteBack(projectMapper, closureRequestMapper, statusRequestMapper,
            changeMapper, acceptanceMapper, terminateMapper, upgradeMapper);
    }

    @Test
    void writeProject_whenUnlinked_updatesFlowInstanceId() {
        RpmProject p = new RpmProject();
        p.setProjectId(10L);
        when(projectMapper.selectById(10L)).thenReturn(p);
        when(projectMapper.update(isNull(), any(Wrapper.class))).thenReturn(1);

        writeBack.writeFlowInstanceId(RpmWorkflowOutboxEntityType.PROJECT, 10L, 99L);

        verify(projectMapper).update(isNull(), any(Wrapper.class));
    }

    @Test
    void writeProject_whenAlreadySameInstance_skipsUpdate() {
        RpmProject p = new RpmProject();
        p.setProjectId(10L);
        p.setFlowInstanceId(99L);
        when(projectMapper.selectById(10L)).thenReturn(p);

        writeBack.writeFlowInstanceId(RpmWorkflowOutboxEntityType.PROJECT, 10L, 99L);

        verify(projectMapper, never()).update(isNull(), any(Wrapper.class));
    }

    @Test
    void writeProject_whenDifferentInstance_throws() {
        RpmProject p = new RpmProject();
        p.setProjectId(10L);
        p.setFlowInstanceId(1L);
        when(projectMapper.selectById(10L)).thenReturn(p);

        assertThrows(IllegalStateException.class,
            () -> writeBack.writeFlowInstanceId(RpmWorkflowOutboxEntityType.PROJECT, 10L, 99L));
    }
}
