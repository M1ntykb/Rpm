package org.dromara.workflow.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.core.enums.BusinessStatusEnum;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.security.event.SecurityEventLogger;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.warm.flow.core.FlowEngine;
import org.dromara.warm.flow.core.dto.FlowParams;
import org.dromara.warm.flow.core.entity.Definition;
import org.dromara.warm.flow.core.entity.Task;
import org.dromara.warm.flow.core.json.JsonConvert;
import org.dromara.warm.flow.core.service.DefService;
import org.dromara.warm.flow.core.service.InsService;
import org.dromara.warm.flow.core.service.TaskService;
import org.dromara.warm.flow.orm.entity.FlowInstance;
import org.dromara.common.core.service.UserService;
import org.dromara.warm.flow.orm.mapper.FlowHisTaskMapper;
import org.dromara.warm.flow.orm.mapper.FlowInstanceMapper;
import org.dromara.warm.flow.orm.mapper.FlowNodeMapper;
import org.dromara.workflow.common.FlowParticipantChecker;
import org.dromara.workflow.domain.bo.FlowInstanceBo;
import org.dromara.workflow.domain.bo.FlowVariableBo;
import org.dromara.workflow.handler.FlowProcessEventHandler;
import org.dromara.workflow.mapper.FlwCategoryMapper;
import org.dromara.workflow.mapper.FlwInstanceBizExtMapper;
import org.dromara.workflow.mapper.FlwInstanceMapper;
import org.dromara.workflow.service.IFlwTaskService;
import org.dromara.workflow.service.support.FlwInstanceRouteAssembler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.MockitoAnnotations;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * BE-02 验收：工作流实例接口的服务层资源归属与租户边界测试。
 * 覆盖同租户横向越权、跨租户越权、批量 ID 越权、管理员/超管授权通道与列表归属约束。
 */
@Tag("dev")
class FlwInstanceServiceAuthTest {

    private static final String TENANT_A = "000001";
    private static final String TENANT_B = "000002";
    private static final String USER_1 = "1001";
    private static final String USER_2 = "1002";

    @Mock
    private InsService insService;
    @Mock
    private DefService defService;
    @Mock
    private TaskService taskService;
    @Mock
    private FlowHisTaskMapper flowHisTaskMapper;
    @Mock
    private FlowInstanceMapper flowInstanceMapper;
    @Mock
    private FlowProcessEventHandler flowProcessEventHandler;
    @Mock
    private IFlwTaskService flwTaskService;
    @Mock
    private FlwInstanceMapper flwInstanceMapper;
    @Mock
    private FlwCategoryMapper flwCategoryMapper;
    @Mock
    private FlowNodeMapper flowNodeMapper;
    @Mock
    private FlwInstanceBizExtMapper flwInstanceBizExtMapper;
    @Mock
    private FlwInstanceRouteAssembler flowInstanceRouteAssembler;
    @Mock
    private UserService userService;
    @Mock
    private SecurityEventLogger securityEventLogger;
    @Mock
    private FlowParticipantChecker flowParticipantChecker;

    private FlwInstanceServiceImpl service;

    private AutoCloseable mocks;
    private MockedStatic<LoginHelper> loginHelper;
    private MockedStatic<TenantHelper> tenantHelper;
    private MockedStatic<StpUtil> stpUtil;

    @BeforeEach
    void setUp() {
        mocks = MockitoAnnotations.openMocks(this);
        service = new FlwInstanceServiceImpl(insService, defService, taskService, flowHisTaskMapper,
            flowInstanceMapper, flowProcessEventHandler, flwTaskService, flwInstanceMapper, flwCategoryMapper,
            flowNodeMapper, flwInstanceBizExtMapper, flowInstanceRouteAssembler, userService,
            securityEventLogger, flowParticipantChecker);
        loginHelper = mockStatic(LoginHelper.class);
        tenantHelper = mockStatic(TenantHelper.class);
        stpUtil = mockStatic(StpUtil.class);
        // 默认：租户 A 的普通用户 USER_1，无任何管理身份
        loginHelper.when(LoginHelper::getUserIdStr).thenReturn(USER_1);
        loginHelper.when(LoginHelper::isSuperAdmin).thenReturn(false);
        loginHelper.when(LoginHelper::isTenantAdmin).thenReturn(false);
        stpUtil.when(() -> StpUtil.hasPermission(anyString())).thenReturn(false);
        tenantHelper.when(TenantHelper::getTenantId).thenReturn(TENANT_A);
    }

    @AfterEach
    void tearDown() throws Exception {
        loginHelper.close();
        tenantHelper.close();
        stpUtil.close();
        mocks.close();
    }

    private static FlowInstance instance(long id, String tenantId, String createBy) {
        FlowInstance instance = new FlowInstance();
        instance.setId(id);
        instance.setTenantId(tenantId);
        instance.setCreateBy(createBy);
        instance.setBusinessId("biz-" + id);
        instance.setDefinitionId(1L);
        return instance;
    }

    @Test
    void closeRemovedProjectInstancesTerminatesLinkedRpmWorkAndSkipsUnrelatedLegacyKey() {
        FlowInstance linked = instance(1L, TENANT_A, USER_1);
        FlowInstance unrelated = instance(2L, TENANT_A, USER_2);
        unrelated.setBusinessId("10");
        unrelated.setDefinitionId(2L);
        Definition rpmDefinition = mock(Definition.class);
        Definition unrelatedDefinition = mock(Definition.class);
        when(rpmDefinition.getFlowCode()).thenReturn("rpm_project_change");
        when(unrelatedDefinition.getFlowCode()).thenReturn("other_workflow");
        when(flowInstanceMapper.selectList(any())).thenReturn(List.of(linked, unrelated));
        when(defService.getById(1L)).thenReturn(rpmDefinition);
        when(defService.getById(2L)).thenReturn(unrelatedDefinition);
        when(taskService.getByInsId(1L)).thenReturn(List.of(mock(Task.class)));
        linked.setFlowStatus(BusinessStatusEnum.TERMINATION.getStatus());
        when(taskService.terminationByInsId(eq(1L), any())).thenReturn(linked);

        service.closeRemovedProjectInstances(10L, Set.of(1L), Set.of(), 1001L);

        ArgumentCaptor<FlowParams> params = ArgumentCaptor.forClass(FlowParams.class);
        verify(taskService).terminationByInsId(eq(1L), params.capture());
        assertEquals("1001", params.getValue().getHandler());
        assertEquals(BusinessStatusEnum.TERMINATION.getStatus(), params.getValue().getFlowStatus());
        assertTrue(params.getValue().isIgnore());
        verify(taskService, never()).terminationByInsId(eq(2L), any());
        verifyNoInteractions(flowHisTaskMapper);
    }

    @Test
    void ownerShouldReadOwnInstance() {
        FlowInstance own = instance(1L, TENANT_A, USER_1);
        when(flowInstanceMapper.selectOne(any())).thenReturn(own);
        Definition definition = mock(Definition.class);
        when(defService.getById(anyLong())).thenReturn(definition);

        assertDoesNotThrow(() -> service.queryByBusinessId(100L));
    }

    @Test
    void sameTenantNonOwnerShouldBeRejected() {
        FlowInstance foreign = instance(2L, TENANT_A, USER_2);
        when(flowInstanceMapper.selectOne(any())).thenReturn(foreign);

        ServiceException ex = assertThrows(ServiceException.class, () -> service.queryByBusinessId(200L));
        assertEquals("流程实例不存在或无权访问", ex.getMessage());
        // 归属校验必须先于流程定义查询，避免信息泄漏
        verifyNoInteractions(defService);
    }

    @Test
    void crossTenantShouldBeRejectedEvenForOwnInstance() {
        FlowInstance otherTenant = instance(3L, TENANT_B, USER_1);
        when(flowInstanceMapper.selectOne(any())).thenReturn(otherTenant);

        ServiceException ex = assertThrows(ServiceException.class, () -> service.queryByBusinessId(300L));
        assertEquals("流程实例不存在或无权访问", ex.getMessage());
        verifyNoInteractions(defService);
    }

    @Test
    void manageAllPermissionShouldReadOthersInstance() {
        stpUtil.when(() -> StpUtil.hasPermission("workflow:instance:manage")).thenReturn(true);
        FlowInstance foreign = instance(4L, TENANT_A, USER_2);
        when(flowInstanceMapper.selectOne(any())).thenReturn(foreign);
        when(defService.getById(anyLong())).thenReturn(mock(Definition.class));

        assertDoesNotThrow(() -> service.queryByBusinessId(400L));
    }

    @Test
    void tenantAdminShouldManageWithinSameTenantOnly() {
        loginHelper.when(LoginHelper::isTenantAdmin).thenReturn(true);
        when(defService.getById(anyLong())).thenReturn(mock(Definition.class));

        // 同租户他人实例：允许
        when(flowInstanceMapper.selectOne(any())).thenReturn(instance(5L, TENANT_A, USER_2));
        assertDoesNotThrow(() -> service.queryByBusinessId(500L));

        // 跨租户实例：拒绝
        when(flowInstanceMapper.selectOne(any())).thenReturn(instance(6L, TENANT_B, USER_2));
        assertThrows(ServiceException.class, () -> service.queryByBusinessId(600L));
    }

    @Test
    void superAdminShouldCrossTenant() {
        loginHelper.when(LoginHelper::isSuperAdmin).thenReturn(true);
        when(flowInstanceMapper.selectOne(any())).thenReturn(instance(7L, TENANT_B, USER_2));
        when(defService.getById(anyLong())).thenReturn(mock(Definition.class));

        assertDoesNotThrow(() -> service.queryByBusinessId(700L));
    }

    @Test
    void nullInstanceShouldBeRejected() {
        when(flowInstanceMapper.selectById(404L)).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.instanceVariable(404L));
    }

    @Test
    void batchDeleteShouldRejectWholeBatchWhenAnyForeignInstanceMixed() {
        FlowInstance own = instance(11L, TENANT_A, USER_1);
        FlowInstance foreign = instance(12L, TENANT_A, USER_2);
        when(flowInstanceMapper.selectByIds(List.of(11L, 12L))).thenReturn(List.of(own, foreign));

        assertThrows(ServiceException.class, () -> service.deleteByInstanceIds(List.of(11L, 12L)));
        // 整批拒绝：不得执行任何删除
        verify(insService, never()).remove(anyList());
    }

    @Test
    void batchDeleteShouldRejectWhenIdCountMismatch() {
        when(flowInstanceMapper.selectByIds(List.of(21L, 22L))).thenReturn(List.of(instance(21L, TENANT_A, USER_1)));

        ServiceException ex = assertThrows(ServiceException.class, () -> service.deleteByInstanceIds(List.of(21L, 22L)));
        assertEquals("流程实例不存在或无权操作", ex.getMessage());
        verify(insService, never()).remove(anyList());
    }

    @Test
    void deleteByBusinessIdsShouldRejectWhenCountMismatch() {
        when(flowInstanceMapper.selectList(any())).thenReturn(List.of(instance(31L, TENANT_A, USER_1)));

        assertThrows(ServiceException.class, () -> service.deleteByBusinessIds(List.of("biz-31", "biz-32")));
        verify(insService, never()).remove(anyList());
    }

    @Test
    void batchDeleteShouldPassAccessCheckForAllOwnInstances() {
        FlowInstance own1 = instance(41L, TENANT_A, USER_1);
        FlowInstance own2 = instance(42L, TENANT_A, USER_1);
        when(flowInstanceMapper.selectByIds(List.of(41L, 42L))).thenReturn(List.of(own1, own2));
        // 引擎侧查无实例时方法返回 false，但归属校验必须先通过（不抛异常）
        when(insService.getByIds(List.of(41L, 42L))).thenReturn(List.of());

        assertDoesNotThrow(() -> service.deleteByInstanceIds(List.of(41L, 42L)));
    }

    @Test
    void runningListShouldRestrictToCreatorForNormalUser() {
        when(flwInstanceMapper.selectInstanceList(any(Page.class), any())).thenReturn(new Page<>());

        service.selectRunningInstanceList(new FlowInstanceBo(), new PageQuery(10, 1));

        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(flwInstanceMapper).selectInstanceList(any(Page.class), captor.capture());
        assertTrue(captor.getValue().getSqlSegment().contains("fi.create_by"));
    }

    @Test
    void runningListShouldNotRestrictManager() {
        stpUtil.when(() -> StpUtil.hasPermission("workflow:instance:manage")).thenReturn(true);
        when(flwInstanceMapper.selectInstanceList(any(Page.class), any())).thenReturn(new Page<>());

        service.selectRunningInstanceList(new FlowInstanceBo(), new PageQuery(10, 1));

        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(flwInstanceMapper).selectInstanceList(any(Page.class), captor.capture());
        assertFalse(captor.getValue().getSqlSegment().contains("fi.create_by"));
    }

    // ---------- BE-02 参与者只读通道（2026-08-12 业务确认） ----------

    @Test
    void participantShouldReadInstanceViaReadOnlyChannel() {
        FlowInstance foreign = instance(50L, TENANT_A, USER_2);
        when(flowInstanceMapper.selectOne(any())).thenReturn(foreign);
        when(flowParticipantChecker.isParticipant(50L, USER_1)).thenReturn(true);
        when(defService.getById(anyLong())).thenReturn(mock(Definition.class));

        assertDoesNotThrow(() -> service.queryByBusinessId(5000L));
    }

    @Test
    void participantShouldReadInstanceVariable() {
        FlowInstance foreign = instance(51L, TENANT_A, USER_2);
        foreign.setVariable("{\"k\":\"v\"}");
        when(flowInstanceMapper.selectById(51L)).thenReturn(foreign);
        when(flowParticipantChecker.isParticipant(51L, USER_1)).thenReturn(true);

        // getVariableMap 依赖引擎静态 JsonConvert，单测中临时注入极简实现并在结束后复原
        JsonConvert original = FlowEngine.jsonConvert;
        FlowEngine.jsonConvert = new JsonConvert() {
            @Override
            public Map<String, Object> strToMap(String json) {
                return cn.hutool.json.JSONUtil.toBean(json, Map.class);
            }

            @Override
            public <T> T strToBean(String json, Class<T> clazz) {
                return null;
            }

            @Override
            public <T> List<T> strToList(String json) {
                return null;
            }

            @Override
            public String objToStr(Object obj) {
                return cn.hutool.json.JSONUtil.toJsonStr(obj);
            }
        };
        try {
            assertDoesNotThrow(() -> service.instanceVariable(51L));
        } finally {
            FlowEngine.jsonConvert = original;
        }
    }

    @Test
    void nonParticipantShouldStillBeRejectedFromReadOnlyChannel() {
        when(flowInstanceMapper.selectOne(any())).thenReturn(instance(52L, TENANT_A, USER_2));
        when(flowParticipantChecker.isParticipant(anyLong(), anyString())).thenReturn(false);

        assertThrows(ServiceException.class, () -> service.queryByBusinessId(5200L));
        verifyNoInteractions(defService);
    }

    @Test
    void participantChannelShouldNotCrossTenant() {
        // 参与者放行不得跨越租户边界：跨租户直接拒绝，不进入参与者判定
        when(flowInstanceMapper.selectOne(any())).thenReturn(instance(53L, TENANT_B, USER_2));

        assertThrows(ServiceException.class, () -> service.queryByBusinessId(5300L));
        verifyNoInteractions(flowParticipantChecker);
    }

    @Test
    void participantShouldNotWriteVariable() {
        // 参与者只读通道不覆盖写操作：updateVariable 仍使用写断言
        FlowInstance foreign = instance(54L, TENANT_A, USER_2);
        when(flowInstanceMapper.selectById(54L)).thenReturn(foreign);
        when(flowParticipantChecker.isParticipant(anyLong(), anyString())).thenReturn(true);
        FlowVariableBo bo = new FlowVariableBo();
        bo.setInstanceId(54L);
        bo.setKey("k");
        bo.setValue("v");

        assertThrows(ServiceException.class, () -> service.updateVariable(bo));
        verify(flowInstanceMapper, never()).updateById(any(FlowInstance.class));
    }

    @Test
    void participantShouldNotDeleteInstance() {
        FlowInstance own = instance(55L, TENANT_A, USER_1);
        FlowInstance participated = instance(56L, TENANT_A, USER_2);
        when(flowInstanceMapper.selectByIds(List.of(55L, 56L))).thenReturn(List.of(own, participated));
        when(flowParticipantChecker.isParticipant(anyLong(), anyString())).thenReturn(true);

        // 删除为写操作：即使 56L 是参与者身份，仍按写断言整批拒绝
        assertThrows(ServiceException.class, () -> service.deleteByInstanceIds(List.of(55L, 56L)));
        verify(insService, never()).remove(anyList());
    }
}
