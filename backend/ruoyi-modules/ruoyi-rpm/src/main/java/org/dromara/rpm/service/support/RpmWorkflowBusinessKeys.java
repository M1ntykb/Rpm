package org.dromara.rpm.service.support;

import org.dromara.common.core.utils.StringUtils;

/**
 * 工作流业务幂等键：{@code entityId:flowCode[:version]}。
 * <p>兼容历史纯数字 {@code businessId}（仅实体主键），便于办结回调解析。</p>
 */
public final class RpmWorkflowBusinessKeys {

    private RpmWorkflowBusinessKeys() {
    }

    public static String compose(Long entityId, String flowCode) {
        if (entityId == null) {
            throw new IllegalArgumentException("entityId is required");
        }
        String code = StringUtils.blankToDefault(flowCode, "unknown");
        return entityId + ":" + code;
    }

    public static String compose(Long entityId, String flowCode, int version) {
        return compose(entityId, flowCode) + ":" + Math.max(version, 0);
    }

    public static Long parseEntityId(String businessId) {
        if (StringUtils.isBlank(businessId)) {
            throw new NumberFormatException("blank businessId");
        }
        String trimmed = businessId.trim();
        int colon = trimmed.indexOf(':');
        String idPart = colon < 0 ? trimmed : trimmed.substring(0, colon);
        return Long.valueOf(idPart);
    }

    public static Long parseEntityIdOrNull(String businessId) {
        try {
            return parseEntityId(businessId);
        } catch (RuntimeException ex) {
            return null;
        }
    }
}
