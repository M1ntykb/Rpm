package org.dromara.workflow.config;

import jakarta.annotation.PostConstruct;
import org.dromara.warm.flow.core.FlowEngine;
import org.dromara.workflow.common.ConditionalOnEnable;
import org.dromara.workflow.handler.WarmFlowDataFillHandler;
import org.dromara.workflow.handler.WarmFlowTenantHandler;
import org.springframework.context.annotation.Configuration;

/**
 * warmFlow配置
 *
 * @author may
 */
@ConditionalOnEnable
@Configuration
public class WarmFlowConfig {

    /**
     * 挂载租户与插入填充：TenantHandler 在 warm-flow 1.8.5 起流 INSERT 路径空转，
     * 真正补 tenant_id 靠 {@link WarmFlowDataFillHandler}（WarmServiceImpl.save → insertFill）。
     * Outbox 消费者起流段另需退出租户忽略（见 RpmWorkflowOutboxConsumer）。
     */
    @PostConstruct
    public void initTenantAndDataFillHandlers() {
        FlowEngine.initTenantHandler(WarmFlowTenantHandler.class.getName());
        FlowEngine.initDataFillHandler(WarmFlowDataFillHandler.class.getName());
    }

}