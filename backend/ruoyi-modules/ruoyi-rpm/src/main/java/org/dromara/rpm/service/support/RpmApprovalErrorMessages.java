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
    /** 状态变更：仅部门负责人/科研管理员可手工审批。 */
    public static final int CODE_STATUS_CHANGE_APPROVE_FORBIDDEN = 520128;
    /** 字段变更：仅部门负责人/科研管理员可手工审批。 */
    public static final int CODE_CHANGE_APPROVE_FORBIDDEN = 520129;
    /** 计划截止日已过期，延期须勾选超期申请。 */
    public static final int CODE_CHANGE_OVERDUE_EXTENSION_REQUIRED = 520130;
    /** 超期延期须填写原因。 */
    public static final int CODE_CHANGE_OVERDUE_REASON_REQUIRED = 520131;
    /** 超期延期目标日期须晚于原截止日期。 */
    public static final int CODE_CHANGE_OVERDUE_TARGET_MUST_EXTEND = 520132;
    /** 验收评审提交发现已有待审批申请（acceptance submitByBo）。 */
    public static final int CODE_ACCEPTANCE_PENDING_EXISTS = 520133;
    /** 验收评审提交人无权限。 */
    public static final int CODE_ACCEPTANCE_SUBMITTER_FORBIDDEN = 520134;
    /** 验收评审流程定义缺失或起流失败。 */
    public static final int CODE_ACCEPTANCE_FLOW_START_FAILED = 520135;
    /** 仅部门负责人或科研管理员可审批验收评审申请。 */
    public static final int CODE_ACCEPTANCE_APPROVE_FORBIDDEN = 520136;
    /** 预算变更须走预算版本流，不可通过字段变更修改总额。 */
    public static final int CODE_CHANGE_BUDGET_USE_VERSION_FLOW = 520137;
    /** 归集报批流程定义缺失或起流失败。 */
    public static final int CODE_COLLECTION_FLOW_START_FAILED = 520138;
    /** 项目终止申请已有待审批记录。 */
    public static final int CODE_TERMINATE_PENDING_EXISTS = 520139;
    /** 项目终止提交人无权限。 */
    public static final int CODE_TERMINATE_SUBMITTER_FORBIDDEN = 520140;
    /** 项目终止流程定义缺失或起流失败。 */
    public static final int CODE_TERMINATE_FLOW_START_FAILED = 520141;
    /** 仅部门负责人或科研管理员可审批项目终止申请。 */
    public static final int CODE_TERMINATE_APPROVE_FORBIDDEN = 520142;
    public static final int CODE_UPGRADE_PENDING_EXISTS = 520150;
    public static final int CODE_UPGRADE_PATH_INVALID = 520151;
    public static final int CODE_UPGRADE_SOURCE_NOT_ELIGIBLE = 520152;
    public static final int CODE_UPGRADE_KIND_FORBIDDEN = 520153;
    public static final int CODE_UPGRADE_FLOW_START_FAILED = 520154;
    public static final int CODE_UPGRADE_SUBMITTER_FORBIDDEN = 520155;
    public static final int CODE_UPGRADE_DRAFT_ONLY = 520156;
    public static final int CODE_UPGRADE_PLAN_PURPOSE_INVALID = 520157;
    public static final int CODE_UPGRADE_CATEGORY_MISMATCH = 520158;
    /** 升类目标预算为负或非法。 */
    public static final int CODE_UPGRADE_BUDGET_INVALID = 520165;
    /** 升类目标计划截止日期早于计划开始日。 */
    public static final int CODE_UPGRADE_PLAN_END_INVALID = 520166;
    /** Outbox 运维：记录不存在。 */
    public static final int CODE_OUTBOX_NOT_FOUND = 520159;
    /** Outbox 运维：当前不是 DEAD，不能重放/回退。 */
    public static final int CODE_OUTBOX_NOT_DEAD = 520160;
    /** DuplicateKey 撞上 DEAD/REVERTED，或业务侧需走重放接口。 */
    public static final int CODE_OUTBOX_DEAD_NEEDS_REPLAY = 520161;
    /** 该实体类型不支持业务回退，或当前业务状态不允许回退。 */
    public static final int CODE_OUTBOX_REVERT_UNSUPPORTED = 520162;
    /** 已有 flowInstanceId，禁止业务回退（应走重放写回或人工核对主库）。 */
    public static final int CODE_OUTBOX_HAS_FLOW_INSTANCE = 520163;
    /** 非超管且无 rpm_admin。 */
    public static final int CODE_OUTBOX_OPS_FORBIDDEN = 520164;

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
    public static final String STATUS_CHANGE_APPROVE_FORBIDDEN = "仅部门负责人或科研管理员可审批状态变更申请";
    public static final String CHANGE_APPROVE_FORBIDDEN = "仅部门负责人或科研管理员可审批字段变更申请";
    public static final String CHANGE_OVERDUE_EXTENSION_REQUIRED = "计划截止日期已过期，延期须勾选「超期延期申请」";
    public static final String CHANGE_OVERDUE_REASON_REQUIRED = "超期延期须填写延期原因";
    public static final String CHANGE_OVERDUE_TARGET_MUST_EXTEND = "超期延期的目标截止日期须晚于原截止日期";
    public static final String ACCEPTANCE_PENDING_EXISTS = "该项目已有待审批的验收评审申请";
    public static final String ACCEPTANCE_SUBMITTER_FORBIDDEN = "仅项目负责人、项目创建人、部门负责人或科研管理员可提交验收评审申请";
    public static final String ACCEPTANCE_FLOW_START_FAILED_PREFIX = "验收评审审批流程发起失败，请在主库部署流程定义编码 ";
    public static final String ACCEPTANCE_APPROVE_FORBIDDEN = "仅部门负责人或科研管理员可审批验收评审申请";
    public static final String CHANGE_BUDGET_USE_VERSION_FLOW =
        "预算变更请使用「项目预算」页的「变更修订」流程，不可通过字段变更直接修改预算总额";
    public static final String COLLECTION_FLOW_START_FAILED_PREFIX = "归集报批审批流程发起失败，请在主库部署流程定义编码 ";
    public static final String TERMINATE_PENDING_EXISTS = "该项目已有待审批的终止申请";
    public static final String TERMINATE_SUBMITTER_FORBIDDEN = "仅项目负责人、项目创建人、部门负责人或科研管理员可提交项目终止申请";
    public static final String TERMINATE_FLOW_START_FAILED_PREFIX = "项目终止审批流程发起失败，请在主库部署流程定义编码 ";
    public static final String TERMINATE_APPROVE_FORBIDDEN = "仅部门负责人或科研管理员可审批项目终止申请";
    public static final String UPGRADE_PENDING_EXISTS = "该项目已有进行中的升类申报，请勿重复发起";
    public static final String UPGRADE_PATH_INVALID = "升级路径仅允许 C→B 或 B→A，禁止跨级或降级";
    public static final String UPGRADE_SOURCE_NOT_ELIGIBLE = "仅已立项且在研/待验收/已完结的标准项目可发起升级";
    public static final String UPGRADE_KIND_FORBIDDEN = "开放性课题与合作研发不可走 A/B/C 升级";
    public static final String UPGRADE_FLOW_START_FAILED_PREFIX = "升类申报审批流程发起失败，请在主库部署流程定义编码 ";
    public static final String UPGRADE_SUBMITTER_FORBIDDEN = "仅项目负责人、项目创建人、部门负责人或科研管理员可提交升类申报";
    public static final String UPGRADE_DRAFT_ONLY = "仅草稿状态的升类申报可修改或提交";
    public static final String UPGRADE_PLAN_PURPOSE_INVALID = "升级须选择用途为「升级窗口」的申报计划";
    public static final String UPGRADE_CATEGORY_MISMATCH = "升级目标类别与申报计划类别不匹配";
    public static final String UPGRADE_BUDGET_INVALID = "升类目标预算不能为负数";
    public static final String UPGRADE_PLAN_END_INVALID = "升类目标计划截止日期不能早于计划开始日期";
    public static final String OUTBOX_NOT_FOUND = "工作流 Outbox 记录不存在";
    public static final String OUTBOX_NOT_DEAD = "仅死信（DEAD）记录可重放或回退业务";
    public static final String OUTBOX_DEAD_NEEDS_REPLAY =
        "该起流命令已死信或已回退，请由科研管理员使用 Outbox 重放接口，或先回退业务后再提交";
    public static final String OUTBOX_REVERT_UNSUPPORTED =
        "当前业务类型或状态不支持自动回退，请使用重放接口或按文档执行 SQL 补偿";
    public static final String OUTBOX_HAS_FLOW_INSTANCE =
        "Outbox 已记录流程实例，禁止回退业务；请重放以完成写回，或先核对主库实例";
    public static final String OUTBOX_OPS_FORBIDDEN = "仅超级管理员或科研管理员可执行 Outbox 运维操作";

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

    public static ServiceException changeOverdueExtensionRequired() {
        return new ServiceException(CHANGE_OVERDUE_EXTENSION_REQUIRED, CODE_CHANGE_OVERDUE_EXTENSION_REQUIRED);
    }

    public static ServiceException changeOverdueReasonRequired() {
        return new ServiceException(CHANGE_OVERDUE_REASON_REQUIRED, CODE_CHANGE_OVERDUE_REASON_REQUIRED);
    }

    public static ServiceException changeOverdueTargetMustExtend() {
        return new ServiceException(CHANGE_OVERDUE_TARGET_MUST_EXTEND, CODE_CHANGE_OVERDUE_TARGET_MUST_EXTEND);
    }

    public static ServiceException acceptancePendingExists() {
        return new ServiceException(ACCEPTANCE_PENDING_EXISTS, CODE_ACCEPTANCE_PENDING_EXISTS);
    }

    public static ServiceException acceptanceSubmitterForbidden() {
        return new ServiceException(ACCEPTANCE_SUBMITTER_FORBIDDEN, CODE_ACCEPTANCE_SUBMITTER_FORBIDDEN);
    }

    public static ServiceException acceptanceFlowStartFailed(String flowCode) {
        return new ServiceException(ACCEPTANCE_FLOW_START_FAILED_PREFIX + flowCode, CODE_ACCEPTANCE_FLOW_START_FAILED);
    }

    public static ServiceException acceptanceApproveForbidden() {
        return new ServiceException(ACCEPTANCE_APPROVE_FORBIDDEN, CODE_ACCEPTANCE_APPROVE_FORBIDDEN);
    }

    public static ServiceException changeBudgetUseVersionFlow() {
        return new ServiceException(CHANGE_BUDGET_USE_VERSION_FLOW, CODE_CHANGE_BUDGET_USE_VERSION_FLOW);
    }

    public static ServiceException collectionFlowStartFailed(String flowCode) {
        return new ServiceException(COLLECTION_FLOW_START_FAILED_PREFIX + flowCode, CODE_COLLECTION_FLOW_START_FAILED);
    }

    public static ServiceException terminatePendingExists() {
        return new ServiceException(TERMINATE_PENDING_EXISTS, CODE_TERMINATE_PENDING_EXISTS);
    }

    public static ServiceException terminateSubmitterForbidden() {
        return new ServiceException(TERMINATE_SUBMITTER_FORBIDDEN, CODE_TERMINATE_SUBMITTER_FORBIDDEN);
    }

    public static ServiceException terminateFlowStartFailed(String flowCode) {
        return new ServiceException(TERMINATE_FLOW_START_FAILED_PREFIX + flowCode, CODE_TERMINATE_FLOW_START_FAILED);
    }

    public static ServiceException terminateApproveForbidden() {
        return new ServiceException(TERMINATE_APPROVE_FORBIDDEN, CODE_TERMINATE_APPROVE_FORBIDDEN);
    }

    public static ServiceException upgradePendingExists() {
        return new ServiceException(UPGRADE_PENDING_EXISTS, CODE_UPGRADE_PENDING_EXISTS);
    }

    public static ServiceException upgradePathInvalid() {
        return new ServiceException(UPGRADE_PATH_INVALID, CODE_UPGRADE_PATH_INVALID);
    }

    public static ServiceException upgradeSourceNotEligible() {
        return new ServiceException(UPGRADE_SOURCE_NOT_ELIGIBLE, CODE_UPGRADE_SOURCE_NOT_ELIGIBLE);
    }

    public static ServiceException upgradeKindForbidden() {
        return new ServiceException(UPGRADE_KIND_FORBIDDEN, CODE_UPGRADE_KIND_FORBIDDEN);
    }

    public static ServiceException upgradeFlowStartFailed(String flowCode) {
        return new ServiceException(UPGRADE_FLOW_START_FAILED_PREFIX + flowCode, CODE_UPGRADE_FLOW_START_FAILED);
    }

    public static ServiceException upgradeSubmitterForbidden() {
        return new ServiceException(UPGRADE_SUBMITTER_FORBIDDEN, CODE_UPGRADE_SUBMITTER_FORBIDDEN);
    }

    public static ServiceException upgradeDraftOnly() {
        return new ServiceException(UPGRADE_DRAFT_ONLY, CODE_UPGRADE_DRAFT_ONLY);
    }

    public static ServiceException upgradePlanPurposeInvalid() {
        return new ServiceException(UPGRADE_PLAN_PURPOSE_INVALID, CODE_UPGRADE_PLAN_PURPOSE_INVALID);
    }

    public static ServiceException upgradeCategoryMismatch() {
        return new ServiceException(UPGRADE_CATEGORY_MISMATCH, CODE_UPGRADE_CATEGORY_MISMATCH);
    }

    public static ServiceException upgradeBudgetInvalid() {
        return new ServiceException(UPGRADE_BUDGET_INVALID, CODE_UPGRADE_BUDGET_INVALID);
    }

    public static ServiceException upgradePlanEndInvalid() {
        return new ServiceException(UPGRADE_PLAN_END_INVALID, CODE_UPGRADE_PLAN_END_INVALID);
    }

    public static ServiceException outboxNotFound() {
        return new ServiceException(OUTBOX_NOT_FOUND, CODE_OUTBOX_NOT_FOUND);
    }

    public static ServiceException outboxNotDead() {
        return new ServiceException(OUTBOX_NOT_DEAD, CODE_OUTBOX_NOT_DEAD);
    }

    public static ServiceException outboxNotRetryable() {
        return new ServiceException("仅待发送、失败或死信的起流任务允许手动重试", CODE_OUTBOX_NOT_DEAD);
    }

    public static ServiceException outboxDeadNeedsReplay() {
        return new ServiceException(OUTBOX_DEAD_NEEDS_REPLAY, CODE_OUTBOX_DEAD_NEEDS_REPLAY);
    }

    public static ServiceException outboxRevertUnsupported() {
        return new ServiceException(OUTBOX_REVERT_UNSUPPORTED, CODE_OUTBOX_REVERT_UNSUPPORTED);
    }

    public static ServiceException outboxHasFlowInstance() {
        return new ServiceException(OUTBOX_HAS_FLOW_INSTANCE, CODE_OUTBOX_HAS_FLOW_INSTANCE);
    }

    public static ServiceException outboxOpsForbidden() {
        return new ServiceException(OUTBOX_OPS_FORBIDDEN, CODE_OUTBOX_OPS_FORBIDDEN);
    }
}
