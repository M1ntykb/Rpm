package org.dromara.rpm.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 工作流 Outbox 配置（{@code rpm.workflow-outbox.*}）。
 */
@Data
@Component
@ConfigurationProperties(prefix = "rpm.workflow-outbox")
public class RpmWorkflowOutboxProperties {

    /** 是否启用提交后立即处理与定时扫描 */
    private boolean enabled = true;

    /** 定时扫描 cron（与 {@code @Scheduled} 默认值一致） */
    private String cron = "0/30 * * * * ?";

    /** 单行最大尝试次数（含首次） */
    private int maxAttempts = 8;

    /** 首次失败后的退避基数（毫秒） */
    private long initialBackoffMs = 5_000L;

    /** 退避上限（毫秒） */
    private long maxBackoffMs = 300_000L;

    /** PROCESSING 超过该毫秒数视为崩溃可回收 */
    private long processingTimeoutMs = 300_000L;

    /** 每轮扫描最多领取条数 */
    private int batchSize = 20;
}
