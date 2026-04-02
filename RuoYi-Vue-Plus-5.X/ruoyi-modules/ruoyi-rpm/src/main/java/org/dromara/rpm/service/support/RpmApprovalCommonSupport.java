package org.dromara.rpm.service.support;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.satoken.utils.LoginHelper;

/**
 * 审批类公共规则支持
 */
public final class RpmApprovalCommonSupport {

    private RpmApprovalCommonSupport() {
    }

    /**
     * 已关联流程实例时，非超管不可走手工审批。
     */
    public static void assertManualApprovalAllowed(Long flowInstanceId) {
        if (flowInstanceId != null && !LoginHelper.isSuperAdmin()) {
            throw new ServiceException("该申请已关联工作流，请在流程中心办理待办；超级管理员仍可在此强制审批");
        }
    }

    /**
     * 统一审批备注截断，避免超长字段导致持久化异常。
     */
    public static String clipRemark(String raw) {
        if (raw == null) {
            return null;
        }
        return raw.length() <= 500 ? raw : raw.substring(0, 500);
    }
}

