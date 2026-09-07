package org.dromara.rpm.service.support;

import org.dromara.common.core.utils.StringUtils;

/**
 * Outbox 幂等键：{@code tenantId|businessId}。
 * <p>{@code businessId} 复用 {@link RpmWorkflowBusinessKeys}（{@code entityId:flowCode[:version]}）。</p>
 */
public final class RpmWorkflowOutboxKeys {

    public static final String DEFAULT_TENANT = "000000";

    private RpmWorkflowOutboxKeys() {
    }

    public static String compose(String tenantId, String businessId) {
        if (StringUtils.isBlank(businessId)) {
            throw new IllegalArgumentException("businessId is required");
        }
        String tenant = StringUtils.blankToDefault(tenantId, DEFAULT_TENANT);
        return tenant + "|" + businessId.trim();
    }
}
