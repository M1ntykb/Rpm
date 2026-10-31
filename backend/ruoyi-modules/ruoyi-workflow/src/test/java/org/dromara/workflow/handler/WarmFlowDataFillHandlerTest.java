package org.dromara.workflow.handler;

import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.warm.flow.core.FlowEngine;
import org.dromara.warm.flow.orm.entity.FlowInstance;
import org.dromara.warm.flow.orm.entity.FlowTask;
import org.dromara.warm.flow.orm.entity.FlowUser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mockStatic;

/**
 * 回归：warm-flow INSERT 填充必须写入 tenant_id，避免待办按租户过滤查不到。
 */
@Tag("dev")
class WarmFlowDataFillHandlerTest {

    private WarmFlowDataFillHandler handler;
    private MockedStatic<TenantHelper> tenantHelper;

    @BeforeEach
    void setUp() {
        handler = new WarmFlowDataFillHandler();
        FlowEngine.initTenantHandler(WarmFlowTenantHandler.class.getName());
        tenantHelper = mockStatic(TenantHelper.class);
        tenantHelper.when(TenantHelper::isEnable).thenReturn(true);
    }

    @AfterEach
    void tearDown() {
        if (tenantHelper != null) {
            tenantHelper.close();
        }
    }

    @Test
    void insertFill_setsTenantIdFromTenantHelper_whenBlank() {
        tenantHelper.when(TenantHelper::getTenantId).thenReturn("000001");
        FlowInstance instance = new FlowInstance();
        assertNull(instance.getTenantId());

        handler.fillTenantIfBlank(instance);

        assertEquals("000001", instance.getTenantId());
    }

    @Test
    void insertFill_defaultsTenant_whenHelperBlank() {
        tenantHelper.when(TenantHelper::getTenantId).thenReturn(null);
        FlowTask task = new FlowTask();

        handler.fillTenantIfBlank(task);

        assertEquals("000000", task.getTenantId());
    }

    @Test
    void insertFill_doesNotOverrideExplicitTenant() {
        tenantHelper.when(TenantHelper::getTenantId).thenReturn("000001");
        FlowUser user = new FlowUser();
        user.setTenantId("000009");

        handler.fillTenantIfBlank(user);

        assertEquals("000009", user.getTenantId());
    }

    @Test
    void insertFill_fillsFlowUserAndTaskConsistently() {
        tenantHelper.when(TenantHelper::getTenantId).thenReturn("000002");
        FlowInstance instance = new FlowInstance();
        FlowTask task = new FlowTask();
        FlowUser user = new FlowUser();

        handler.insertFill(instance);
        handler.insertFill(task);
        handler.insertFill(user);

        assertEquals("000002", instance.getTenantId());
        assertEquals("000002", task.getTenantId());
        assertEquals("000002", user.getTenantId());
    }
}