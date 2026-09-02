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
     * 已关联流程实例时，非超管不可走手工审批（适用于变更/状态申请等全路径拦截）。
     */
    public static void assertManualApprovalAllowed(Long flowInstanceId) {
        if (flowInstanceId != null && !LoginHelper.isSuperAdmin()) {
            throw RpmApprovalErrorMessages.manualApprovalForbiddenByFlow();
        }
    }

    /**
     * 正式申报审批页：已关联流程实例时，非超管不可手工「通过」（应在流程中心办结）；
     * 手工「驳回」允许科研管理员操作，用于联动终止该实例并仅清空当前项目的 {@code flow_instance_id}。
     *
     * @param normalizedApproveResult 归一化后的办理结果，如 PASS、REJECT
     */
    public static void assertManualPassAllowedWhenFlowLinked(Long flowInstanceId, String normalizedApproveResult) {
        if (!"PASS".equals(normalizedApproveResult)) {
            return;
        }
        assertManualApprovalAllowed(flowInstanceId);
    }

    private static final int MAX_REMARK = 500;
    private static final int MAX_OPINION = 2000;
    private static final int MAX_APPROVAL_TITLE = 200;

    /**
     * 驳回理由必填（业务优化 5.2）：approved 非 TRUE（即驳回）时 remark 不可为空，
     * 驳回理由将写入通知，减少「驳回-追问-再驳回」来回。
     */
    public static void assertRejectRemarkRequired(Boolean approved, String remark) {
        if (!Boolean.TRUE.equals(approved) && org.dromara.common.core.utils.StringUtils.isBlank(remark)) {
            throw new ServiceException("驳回时必须填写驳回理由");
        }
    }

    /**
     * 统一审批备注截断，与库表 {@code remark varchar(500)} 一致。
     */
    public static String clipRemark(String raw) {
        return clipToLength(raw, MAX_REMARK);
    }

    /**
     * 意见类字段截断，与库表 {@code varchar(2000)} 一致。
     */
    public static String clipOpinion(String raw) {
        return clipToLength(raw, MAX_OPINION);
    }

    /**
     * 审批标题截断，与库表 {@code approval_title varchar(200)} 一致。
     */
    public static String clipApprovalTitle(String raw) {
        return clipToLength(raw, MAX_APPROVAL_TITLE);
    }

    static String clipToLength(String raw, int max) {
        if (raw == null) {
            return null;
        }
        if (max <= 0) {
            return "";
        }
        return raw.length() <= max ? raw : raw.substring(0, max);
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

