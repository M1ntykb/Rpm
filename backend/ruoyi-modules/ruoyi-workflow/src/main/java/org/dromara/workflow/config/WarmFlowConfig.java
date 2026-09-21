package org.dromara.workflow.config;

import jakarta.annotation.PostConstruct;
import org.dromara.warm.flow.core.FlowEngine;
import org.dromara.workflow.common.ConditionalOnEnable;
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
     * 挂载租户填充处理器（当前 warm-flow 1.8.5 该钩子空转，注册仅为未来启用兜底；
     * 生产修复在 Outbox 消费者起流段退出租户忽略，见 RpmWorkflowOutboxConsumer）。
     */
    @PostConstruct
    public void initTenantHandler() {
        FlowEngine.initTenantHandler(WarmFlowTenantHandler.class.getName());
    }

}

