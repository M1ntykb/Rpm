package org.dromara.rpm.service.support;

import org.dromara.common.core.exception.ServiceException;

/**
 * 审批链路统一业务异常文案常量，避免多服务字符串漂移。
 *
 * <p>错误码约定（RPM 审批域）：</p>
 * <ul>
 *   <li><code>5201xx</code>：状态变更/字段变更审批链路（submit/approve/workflow 降级）</li>
 *   <li><code>520101~520149</code>：已分配区（当前文件维护）</li>
 *   <li><code>520150~520199</code>：预留给后续审批链路扩展（如撤销、批量审批、重试）</li>
 * </ul>
 *
 * <p>新增错误码规则：</p>
 * <ul>
 *   <li>必须同步新增：<code>CODE_*</code> + 对应文案常量 + <code>ServiceException</code> 工厂方法</li>
 *   <li>优先复用已有语义，不重复定义同义 code</li>
 *   <li>测试中至少覆盖一个 <code>ex.getCode()</code> 断言</li>
 * </ul>
 */
public final class RpmApprovalErrorMessages {

    private RpmApprovalErrorMessages() {
    }

    /** 审批入口仅允许待审批单据（status/change approveByBo）。 */
    public static final int CODE_ONLY_SUBMITTED_CAN_APPROVE = 520101;
    /** 状态变更审批时，申请快照状态与当前项目状态不一致（status approveByBo）。 */
    public static final int CODE_STATUS_SNAPSHOT_MISMATCH = 520102;
    /** 字段变更审批时，申请快照关键字段与当前项目不一致（change snapshot一致性校验）。 */
    public static final int CODE_CHANGE_SNAPSHOT_MISMATCH = 520103;
    /** 状态变更提交目标为禁止状态 PREPARING/APPROVING（status submitByBo）。 */
    public static final int CODE_STATUS_TARGET_FORBIDDEN = 520104;
    /** 状态变更提交 from->to 组合不在白名单（status submitByBo）。 */
    public static final int CODE_STATUS_TRANSITION_NOT_ALLOWED = 520105;
    /** 状态变更提交发现已有待审批申请（status submitByBo）。 */
    public static final int CODE_STATUS_PENDING_EXISTS = 520106;
    /** 字段变更提交发现已有待审批申请（change submitByBo）。 */
    public static final int CODE_CHANGE_PENDING_EXISTS = 520107;
    /** 字段变更提交未检测到有效差异（change submitByBo）。 */
    public static final int CODE_CHANGE_NO_EFFECTIVE_DIFF = 520108;
    /** 审批链路项目不存在（status/change submit/approve 共用）。 */
    public static final int CODE_PROJECT_NOT_FOUND = 520109;
    /** 审批链路申请不存在（status/change mustGet/mustGetForUpdate）。 */
    public static final int CODE_REQUEST_NOT_FOUND = 520110;
    /** 审批链路获取登录态为空（submitter 校验）。 */
    public static final int CODE_NOT_LOGGED_IN = 520111;
    /** 审批管理：当前项目不在可审批阶段。 */
    public static final int CODE_PROJECT_NOT_IN_APPROVAL_STAGE = 520112;
    /** 审批管理：当前角色无权审批预申报项目。 */
    public static final int CODE_ROLE_CANNOT_APPROVE_PRE = 520113;
    /** 审批管理：当前角色无权审批正式申报项目。 */
    public static final int CODE_ROLE_CANNOT_APPROVE_FORMAL = 520114;
    /** 审批管理：审批结果仅支持 PASS/REJECT。 */
    public static final int CODE_APPROVE_RESULT_INVALID = 520115;
    /** 审批管理：无权查看审批详情。 */
    public static final int CODE_APPROVAL_DETAIL_FORBIDDEN = 520116;
    /** 审批管理：无权查看正式申报阶段审批详情。 */
    public static final int CODE_FORMAL_APPROVAL_DETAIL_FORBIDDEN = 520117;
    /** 审批管理：申报阶段参数无效。 */
    public static final int CODE_APPLY_STATUS_PARAM_INVALID = 520118;
    /** 审批管理：审批状态筛选参数无效。 */
    public static final int CODE_APPROVE_STATUS_PARAM_INVALID = 520119;
    /** 审批管理：项目不在审批清单范围。 */
    public static final int CODE_PROJECT_NOT_IN_APPROVAL_LIST = 520120;
    /** 审批管理：项目编号生成失败。 */
    public static final int CODE_PROJECT_NO_GENERATE_FAILED = 520121;
    /** 状态变更提交人无权限。 */
    public static final int CODE_STATUS_SUBMITTER_FORBIDDEN = 520122;
    /** 字段变更提交人无权限。 */
    public static final int CODE_CHANGE_SUBMITTER_FORBIDDEN = 520123;
    /** 状态变更流程定义缺失或起流失败。 */
    public static final int CODE_STATUS_FLOW_START_FAILED = 520124;
    /** 字段变更流程定义缺失或起流失败。 */
    public static final int CODE_CHANGE_FLOW_START_FAILED = 520125;
    /** 手工审批时，申请已绑定流程实例（应去流程中心办理）。 */
    public static final int CODE_MANUAL_APPROVAL_FORBIDDEN_BY_FLOW = 520126;
    /** 变更快照 JSON 解析失败。 */
    public static final int CODE_CHANGE_SNAPSHOT_PARSE_FAILED = 520127;
    /** 仅科研管理员可审批状态变更申请。 */
    public static final int CODE_STATUS_CHANGE_APPROVE_FORBIDDEN = 520128;
    /** 仅科研管理员可审批字段变更申请。 */
    public static final int CODE_CHANGE_APPROVE_FORBIDDEN = 520129;

    public static final String ONLY_SUBMITTED_CAN_APPROVE = "仅待审批的申请可办理";
    public static final String STATUS_SNAPSHOT_MISMATCH = "项目当前状态与申请快照不一致，无法审批，请先撤销或等待业务处理完成";
    public static final String CHANGE_SNAPSHOT_MISMATCH = "项目当前关键字段与申请快照不一致，无法审批，请重新发起申请";
    public static final String STATUS_TARGET_FORBIDDEN = "不允许申请变更为「筹备」或「立项审批中」状态";
    public static final String STATUS_TRANSITION_NOT_ALLOWED = "当前状态与目标状态的组合不在允许的变更范围内";
    public static final String STATUS_PENDING_EXISTS = "该项目已有待审批的状态变更申请";
    public static final String CHANGE_PENDING_EXISTS = "该项目已有待审批的字段变更申请";
    public static final String CHANGE_NO_EFFECTIVE_DIFF = "未检测到有效字段变化，请至少修改预算/负责人/期限/任务中的一项";
    public static final String PROJECT_NOT_FOUND = "项目不存在";
    public static final String REQUEST_NOT_FOUND = "申请不存在";
    public static final String NOT_LOGGED_IN = "未登录";
    public static final String PROJECT_NOT_IN_APPROVAL_STAGE = "当前项目不在可审批阶段";
    public static final String ROLE_CANNOT_APPROVE_PRE = "当前角色无权审批预申报项目";
    public static final String ROLE_CANNOT_APPROVE_FORMAL = "当前角色无权审批正式申报项目";
    public static final String APPROVE_RESULT_INVALID = "审批结果仅支持 PASS 或 REJECT";
    public static final String APPROVAL_DETAIL_FORBIDDEN = "无权查看审批详情";
    public static final String FORMAL_APPROVAL_DETAIL_FORBIDDEN = "无权查看正式申报阶段审批详情";
    public static final String APPLY_STATUS_PARAM_INVALID = "申报阶段参数无效";
    public static final String APPROVE_STATUS_PARAM_INVALID = "审批状态筛选仅支持 PENDING、APPROVED、REJECTED";
    public static final String PROJECT_NOT_IN_APPROVAL_LIST = "当前项目不在审批清单范围内";
    public static final String PROJECT_NO_GENERATE_FAILED = "项目编号生成失败，请稍后重试";
    public static final String STATUS_SUBMITTER_FORBIDDEN = "仅项目负责人、项目创建人、部门负责人或科研管理员可提交状态变更申请";
    public static final String CHANGE_SUBMITTER_FORBIDDEN = "仅项目负责人、项目创建人、部门负责人或科研管理员可提交字段变更申请";
    public static final String STATUS_FLOW_START_FAILED_PREFIX = "状态变更审批流程发起失败，请在主库部署流程定义编码 ";
    public static final String CHANGE_FLOW_START_FAILED_PREFIX = "字段变更审批流程发起失败，请在主库部署流程定义编码 ";
    public static final String MANUAL_APPROVAL_FORBIDDEN_BY_FLOW = "该申请已关联工作流，请在流程中心办理待办；超级管理员仍可在此强制审批";
    public static final String CHANGE_SNAPSHOT_PARSE_FAILED = "快照解析失败：{}";
    public static final String STATUS_CHANGE_APPROVE_FORBIDDEN = "仅科研管理员可审批状态变更申请";
    public static final String CHANGE_APPROVE_FORBIDDEN = "仅科研管理员可审批字段变更申请";

    public static ServiceException onlySubmittedCanApprove() {
        return new ServiceException(ONLY_SUBMITTED_CAN_APPROVE, CODE_ONLY_SUBMITTED_CAN_APPROVE);
    }

    public static ServiceException statusSnapshotMismatch() {
        return new ServiceException(STATUS_SNAPSHOT_MISMATCH, CODE_STATUS_SNAPSHOT_MISMATCH);
    }

    public static ServiceException changeSnapshotMismatch() {
        return new ServiceException(CHANGE_SNAPSHOT_MISMATCH, CODE_CHANGE_SNAPSHOT_MISMATCH);
    }

    public static ServiceException statusTargetForbidden() {
        return new ServiceException(STATUS_TARGET_FORBIDDEN, CODE_STATUS_TARGET_FORBIDDEN);
    }

    public static ServiceException statusTransitionNotAllowed() {
        return new ServiceException(STATUS_TRANSITION_NOT_ALLOWED, CODE_STATUS_TRANSITION_NOT_ALLOWED);
    }

    public static ServiceException statusPendingExists() {
        return new ServiceException(STATUS_PENDING_EXISTS, CODE_STATUS_PENDING_EXISTS);
    }

    public static ServiceException changePendingExists() {
        return new ServiceException(CHANGE_PENDING_EXISTS, CODE_CHANGE_PENDING_EXISTS);
    }

    public static ServiceException changeNoEffectiveDiff() {
        return new ServiceException(CHANGE_NO_EFFECTIVE_DIFF, CODE_CHANGE_NO_EFFECTIVE_DIFF);
    }

    public static ServiceException projectNotFound() {
        return new ServiceException(PROJECT_NOT_FOUND, CODE_PROJECT_NOT_FOUND);
    }

    public static ServiceException requestNotFound() {
        return new ServiceException(REQUEST_NOT_FOUND, CODE_REQUEST_NOT_FOUND);
    }

    public static ServiceException notLoggedIn() {
        return new ServiceException(NOT_LOGGED_IN, CODE_NOT_LOGGED_IN);
    }

    public static ServiceException projectNotInApprovalStage() {
        return new ServiceException(PROJECT_NOT_IN_APPROVAL_STAGE, CODE_PROJECT_NOT_IN_APPROVAL_STAGE);
    }

    public static ServiceException roleCannotApprovePre() {
        return new ServiceException(ROLE_CANNOT_APPROVE_PRE, CODE_ROLE_CANNOT_APPROVE_PRE);
    }

    public static ServiceException roleCannotApproveFormal() {
        return new ServiceException(ROLE_CANNOT_APPROVE_FORMAL, CODE_ROLE_CANNOT_APPROVE_FORMAL);
    }

    public static ServiceException approveResultInvalid() {
        return new ServiceException(APPROVE_RESULT_INVALID, CODE_APPROVE_RESULT_INVALID);
    }

    public static ServiceException approvalDetailForbidden() {
        return new ServiceException(APPROVAL_DETAIL_FORBIDDEN, CODE_APPROVAL_DETAIL_FORBIDDEN);
    }

    public static ServiceException formalApprovalDetailForbidden() {
        return new ServiceException(FORMAL_APPROVAL_DETAIL_FORBIDDEN, CODE_FORMAL_APPROVAL_DETAIL_FORBIDDEN);
    }

    public static ServiceException applyStatusParamInvalid() {
        return new ServiceException(APPLY_STATUS_PARAM_INVALID, CODE_APPLY_STATUS_PARAM_INVALID);
    }

    public static ServiceException approveStatusParamInvalid() {
        return new ServiceException(APPROVE_STATUS_PARAM_INVALID, CODE_APPROVE_STATUS_PARAM_INVALID);
    }

    public static ServiceException projectNotInApprovalList() {
        return new ServiceException(PROJECT_NOT_IN_APPROVAL_LIST, CODE_PROJECT_NOT_IN_APPROVAL_LIST);
    }

    public static ServiceException projectNoGenerateFailed() {
        return new ServiceException(PROJECT_NO_GENERATE_FAILED, CODE_PROJECT_NO_GENERATE_FAILED);
    }

    public static ServiceException statusSubmitterForbidden() {
        return new ServiceException(STATUS_SUBMITTER_FORBIDDEN, CODE_STATUS_SUBMITTER_FORBIDDEN);
    }

    public static ServiceException changeSubmitterForbidden() {
        return new ServiceException(CHANGE_SUBMITTER_FORBIDDEN, CODE_CHANGE_SUBMITTER_FORBIDDEN);
    }

    public static ServiceException statusFlowStartFailed(String flowCode) {
        return new ServiceException(STATUS_FLOW_START_FAILED_PREFIX + flowCode, CODE_STATUS_FLOW_START_FAILED);
    }

    public static ServiceException changeFlowStartFailed(String flowCode) {
        return new ServiceException(CHANGE_FLOW_START_FAILED_PREFIX + flowCode, CODE_CHANGE_FLOW_START_FAILED);
    }

    public static ServiceException manualApprovalForbiddenByFlow() {
        return new ServiceException(MANUAL_APPROVAL_FORBIDDEN_BY_FLOW, CODE_MANUAL_APPROVAL_FORBIDDEN_BY_FLOW);
    }

    public static ServiceException changeSnapshotParseFailed(String detail) {
        return new ServiceException(
            CHANGE_SNAPSHOT_PARSE_FAILED.replace("{}", detail),
            CODE_CHANGE_SNAPSHOT_PARSE_FAILED);
    }

    public static ServiceException statusChangeApproveForbidden() {
        return new ServiceException(STATUS_CHANGE_APPROVE_FORBIDDEN, CODE_STATUS_CHANGE_APPROVE_FORBIDDEN);
    }

    public static ServiceException changeApproveForbidden() {
        return new ServiceException(CHANGE_APPROVE_FORBIDDEN, CODE_CHANGE_APPROVE_FORBIDDEN);
    }
}
