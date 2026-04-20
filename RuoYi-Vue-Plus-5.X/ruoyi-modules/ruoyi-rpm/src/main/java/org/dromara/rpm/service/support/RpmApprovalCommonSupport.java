package org.dromara.rpm.service.support;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.domain.vo.RpmApprovalManageVo;

/**
 * 审批类公共规则支持
 */
public final class RpmApprovalCommonSupport {

    public static final String FORMAL_APPROVAL_CHANNEL_FLOW_CENTER = "FLOW_CENTER";
    public static final String FORMAL_APPROVAL_CHANNEL_APPROVAL_PAGE = "APPROVAL_PAGE";
    public static final String FORMAL_APPROVAL_CHANNEL_NA = "NA";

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

    /**
     * 正式申报是否已关联流程实例。
     */
    public static boolean isFormalWorkflowLinked(Long flowInstanceId, String applyStatusFormalCode, String applyStatus) {
        return applyStatusFormalCode.equals(applyStatus) && flowInstanceId != null;
    }

    /**
     * 为审批管理 VO 统一填充正式申报渠道提示。
     */
    public static void applyFormalWorkflowHints(RpmApprovalManageVo vo, String applyStatusFormalCode) {
        if (vo == null) {
            return;
        }
        if (!applyStatusFormalCode.equals(vo.getApplyStatus())) {
            vo.setFormalWorkflowLinked(Boolean.FALSE);
            vo.setFormalApprovalChannel(FORMAL_APPROVAL_CHANNEL_NA);
            return;
        }
        boolean linked = vo.getFlowInstanceId() != null;
        vo.setFormalWorkflowLinked(linked);
        vo.setFormalApprovalChannel(linked ? FORMAL_APPROVAL_CHANNEL_FLOW_CENTER : FORMAL_APPROVAL_CHANNEL_APPROVAL_PAGE);
    }
}

