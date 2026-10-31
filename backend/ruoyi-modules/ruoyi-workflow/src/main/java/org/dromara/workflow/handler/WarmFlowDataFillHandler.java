package org.dromara.workflow.handler;

import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.warm.flow.core.FlowEngine;
import org.dromara.warm.flow.core.entity.RootEntity;
import org.dromara.warm.flow.core.handler.DataFillHandler;
import org.dromara.warm.flow.core.handler.TenantHandler;

/**
 * warm-flow 插入填充：在默认 create/update 填充之外，写入 tenant_id。
 *
 * <p>背景：warm-flow 1.8.5 的 {@link TenantHandler} 仅被注册、从未在 INSERT 路径调用；
 * 默认 {@link DataFillHandler} 也不填租户。flow_* 自管 INSERT 因此可能留下 tenant_id=NULL，
 * 而待办自定义 SQL / 租户插件按 tenant_id 过滤时查不到（Outbox 已起流、待办不可见）。</p>
 *
 * <p>本处理器在 {@link #insertFill} 中把当前租户（或默认 000000）写到实体，
 * 即使外层曾开启 TenantHelper.ignore，实体字段仍会随 INSERT 落库。</p>
 *
 * @author Mint
 */
public class WarmFlowDataFillHandler implements DataFillHandler {

    /** 与 sys_tenant 默认租户、WarmFlowTenantHandler 一致 */
    static final String DEFAULT_TENANT = "000000";

    @Override
    public void insertFill(Object object) {
        DataFillHandler.super.insertFill(object);
        fillTenantIfBlank(object);
    }

    @Override
    public void updateFill(Object object) {
        DataFillHandler.super.updateFill(object);
        fillTenantIfBlank(object);
    }

    /**
     * 仅当实体 tenantId 为空时补齐，避免覆盖显式指定的跨租户同步等场景。
     */
    void fillTenantIfBlank(Object object) {
        if (!(object instanceof RootEntity entity)) {
            return;
        }
        if (StringUtils.isNotBlank(entity.getTenantId())) {
            return;
        }
        entity.setTenantId(resolveTenantId());
    }

    static String resolveTenantId() {
        try {
            TenantHandler tenantHandler = FlowEngine.tenantHandler();
            if (tenantHandler != null) {
                String fromHandler = tenantHandler.getTenantId();
                if (StringUtils.isNotBlank(fromHandler)) {
                    return fromHandler;
                }
            }
        } catch (RuntimeException ignored) {
            // FlowEngine 未初始化时回退
        }
        try {
            String tenantId = TenantHelper.getTenantId();
            return StringUtils.isBlank(tenantId) ? DEFAULT_TENANT : tenantId;
        } catch (RuntimeException ex) {
            return DEFAULT_TENANT;
        }
    }
}