package org.dromara.workflow.handler;

import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.warm.flow.core.handler.TenantHandler;

/**
 * warm-flow 租户填充：新流程实例/任务/办理人写入当前租户。
 *
 * <p>背景（2026-09-21）：warm-flow 自管 INSERT 不经 MyBatis-Plus 租户插件补列，
 * 未接 TenantHandler 时 flow_instance/flow_task/flow_user 的 tenant_id 恒为 NULL；
 * 而 ruoyi-workflow 自定义待办查询（FlwTaskMapper XML）会按租户过滤，导致
 * Outbox 起的流程在待办列表查不到。挂上本处理器后可供 DataFill / 查询侧读取；真正 INSERT 补列见 WarmFlowDataFillHandler（1.8.5 的 TenantHandler 钩子空转）。
 *
 * <p>无线程上下文租户时回退默认租户（本系统事实单租户 000000）。
 *
 * @author Mint
 */
public class WarmFlowTenantHandler implements TenantHandler {

    /** 与 sys_tenant 默认租户一致；避免硬编码串散落 */
    private static final String DEFAULT_TENANT = "000000";

    @Override
    public String getTenantId() {
        String tenantId = TenantHelper.getTenantId();
        return StringUtils.isBlank(tenantId) ? DEFAULT_TENANT : tenantId;
    }
}
