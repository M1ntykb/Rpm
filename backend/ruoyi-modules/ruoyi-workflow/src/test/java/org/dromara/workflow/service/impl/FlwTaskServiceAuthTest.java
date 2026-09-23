package org.dromara.workflow.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.service.UserService;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.warm.flow.core.entity.Instance;
import org.dromara.warm.flow.core.entity.Task;
import org.dromara.warm.flow.core.service.DefService;
import org.dromara.warm.flow.core.service.HisTaskService;
import org.dromara.warm.flow.core.service.InsService;
import org.dromara.warm.flow.core.service.NodeService;
import org.dromara.warm.flow.core.service.TaskService;
import org.dromara.warm.flow.orm.mapper.FlowHisTaskMapper;
import org.dromara.warm.flow.orm.mapper.FlowInstanceMapper;
import org.dromara.warm.flow.orm.mapper.FlowNodeMapper;
import org.dromara.warm.flow.orm.mapper.FlowTaskMapper;
import org.dromara.workflow.common.FlowParticipantChecker;
import org.dromara.workflow.mapper.FlwCategoryMapper;
import org.dromara.workflow.mapper.FlwInstanceBizExtMapper;
import org.dromara.workflow.mapper.FlwTaskMapper;
import org.dromara.workflow.service.IFlwCommonService;
import org.dromara.workflow.service.IFlwNodeExtService;
import org.dromara.workflow.service.IFlwTaskAssigneeService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * getTask 任务级 IDOR 防护测试：任务详情仅允许管理通道 / 流程发起人 / 任务参与者读取。
 */
@Tag("dev")
class FlwTaskServiceAuthTest {

    private static final Long INSTANCE_ID = 100L;
    private static final String USER_1 = "1001";
    private static final String USER_2 = "1002";

    @Mock
    private TaskService taskService;
    @Mock
    private InsService insService;
    @Mock
    private DefService defService;
    @Mock
    private HisTaskService hisTaskService;
    @Mock
    private NodeService nodeService;
    @Mock
    private FlowInstanceMapper flowInstanceMapper;
    @Mock
    private FlowTaskMapper flowTaskMapper;
    @Mock
    private FlowHisTaskMapper flowHisTaskMapper;
    @Mock
    private UserService userService;
    @Mock
    private FlwTaskMapper flwTaskMapper;
    @Mock
    private FlwCategoryMapper flwCategoryMapper;
    @Mock
    private FlowNodeMapper flowNodeMapper;
    @Mock
    private IFlwTaskAssigneeService flwTaskAssigneeService;
    @Mock
    private IFlwCommonService flwCommonService;
    @Mock
    private IFlwNodeExtService flwNodeExtService;
    @Mock
    private FlwInstanceBizExtMapper flwInstanceBizExtMapper;
    @Mock
    private FlowParticipantChecker flowParticipantChecker;

    private FlwTaskServiceImpl service;

    private AutoCloseable mocks;
    private MockedStatic<LoginHelper> loginHelper;
    private MockedStatic<StpUtil> stpUtil;

    @BeforeEach
    void setUp() {
        mocks = MockitoAnnotations.openMocks(this);
        service = new FlwTaskServiceImpl(taskService, insService, defService, hisTaskService, nodeService,
            flowInstanceMapper, flowTaskMapper, flowHisTaskMapper, userService, flwTaskMapper, flwCategoryMapper,
            flowNodeMapper, flwTaskAssigneeService, flwCommonService, flwNodeExtService, flwInstanceBizExtMapper,
            flowParticipantChecker);
        loginHelper = mockStatic(LoginHelper.class);
        stpUtil = mockStatic(StpUtil.class);
        // 默认：普通用户 USER_1，无管理身份
        loginHelper.when(LoginHelper::getUserIdStr).thenReturn(USER_1);
        loginHelper.when(LoginHelper::isSuperAdmin).thenReturn(false);
        loginHelper.when(LoginHelper::isTenantAdmin).thenReturn(false);
        stpUtil.when(() -> StpUtil.hasPermission(anyString())).thenReturn(false);
    }

    @AfterEach
    void tearDown() throws Exception {
        loginHelper.close();
        stpUtil.close();
        mocks.close();
    }

    private static Task task() {
        Task task = mock(Task.class);
        when(task.getInstanceId()).thenReturn(INSTANCE_ID);
        return task;
    }

    private static Instance instanceCreatedBy(String userId) {
        Instance instance = mock(Instance.class);
        when(instance.getCreateBy()).thenReturn(userId);
        return instance;
    }

    @Test
    void initiatorShouldPassTaskReadCheck() {
        assertDoesNotThrow(() -> service.assertTaskReadAccess(task(), instanceCreatedBy(USER_1)));
        // 发起人通道直接放行，无需参与者判定
        verifyNoInteractions(flowParticipantChecker);
    }

    @Test
    void participantShouldPassTaskReadCheck() {
        when(flowParticipantChecker.isParticipant(INSTANCE_ID, USER_1)).thenReturn(true);

        assertDoesNotThrow(() -> service.assertTaskReadAccess(task(), instanceCreatedBy(USER_2)));
    }

    @Test
    void monitorPermissionShouldPassTaskReadCheck() {
        stpUtil.when(() -> StpUtil.hasPermission("workflow:task:monitor")).thenReturn(true);

        assertDoesNotThrow(() -> service.assertTaskReadAccess(task(), instanceCreatedBy(USER_2)));
        verifyNoInteractions(flowParticipantChecker);
    }

    @Test
    void superAdminShouldPassTaskReadCheck() {
        loginHelper.when(LoginHelper::isSuperAdmin).thenReturn(true);

        assertDoesNotThrow(() -> service.assertTaskReadAccess(task(), instanceCreatedBy(USER_2)));
    }

    @Test
    void ignoreShouldSkipHandleAssigneeCheck() {
        assertDoesNotThrow(() -> service.assertTaskHandleAccess(99L, true));
    }

    @Test
    void containsAssignee_onlyCurrentHopUser() {
        org.dromara.common.core.domain.dto.UserDTO assigned = new org.dromara.common.core.domain.dto.UserDTO();
        assigned.setUserId(1001L);
        assertTrue(FlwTaskServiceImpl.containsAssignee(USER_1, java.util.List.of(assigned)));
        assertFalse(FlwTaskServiceImpl.containsAssignee(USER_2, java.util.List.of(assigned)));
        assertFalse(FlwTaskServiceImpl.containsAssignee(USER_1, java.util.List.of()));
    }

    @Test
    void unrelatedUserShouldBeRejected() {
        when(flowParticipantChecker.isParticipant(anyLong(), anyString())).thenReturn(false);

        ServiceException ex = assertThrows(ServiceException.class,
            () -> service.assertTaskReadAccess(task(), instanceCreatedBy(USER_2)));
        assertEquals("任务不存在或无权访问", ex.getMessage());
    }
}
