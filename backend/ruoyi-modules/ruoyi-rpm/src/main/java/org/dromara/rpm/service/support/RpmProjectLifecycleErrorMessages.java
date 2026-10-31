package org.dromara.rpm.service.support;

import org.dromara.common.core.exception.ServiceException;

/**
 * 项目生命周期域统一业务异常（错误码段 {@code 5208xx}）。
 *
 * <p>项目不存在、未登录、编号生成失败分别复用 {@link RpmApprovalErrorMessages}（520109/520111/520121）。</p>
 */
public final class RpmProjectLifecycleErrorMessages {

    private RpmProjectLifecycleErrorMessages() {
    }

    /** 仅项目负责人、项目创建人、部门负责人或科研管理员可提交结题申请。 */
    public static final int CODE_CLOSURE_SUBMITTER_FORBIDDEN = 520801;
    /** 结题申请前缺少必配材料类型。 */
    public static final int CODE_CLOSURE_DOC_TYPE_MISSING = 520802;
    /** 结题申请前缺少必传材料附件。 */
    public static final int CODE_CLOSURE_FILES_MISSING = 520803;
    /** 项目已完结，禁止修改项目信息。 */
    public static final int CODE_INFO_WRITE_COMPLETED = 520804;
    /** 已进入正式申报阶段，须撤回或走变更流程后再修改。 */
    public static final int CODE_INFO_WRITE_FORMAL = 520805;
    /** 项目类别非法。 */
    public static final int CODE_PROJECT_CATEGORY_INVALID = 520806;
    /** 无权删除所选项目或数据已不存在。 */
    public static final int CODE_DELETE_FORBIDDEN = 520807;
    /** 仅草稿状态的项目可删除。 */
    public static final int CODE_DELETE_DRAFT_ONLY = 520808;
    /** 项目已完结，禁止再次提交预申报。 */
    public static final int CODE_PRE_APPLY_COMPLETED = 520809;
    /** 仅草稿可提交预申报。 */
    public static final int CODE_PRE_APPLY_DRAFT_ONLY = 520810;
    /** 项目已完结，禁止再次提交正式申报。 */
    public static final int CODE_FORMAL_APPLY_COMPLETED = 520811;
    /** 须先完成预申报后再提交正式申报。 */
    public static final int CODE_FORMAL_APPLY_PRE_REQUIRED = 520812;
    /** 仅在研状态项目允许申请完结。 */
    public static final int CODE_COMPLETE_IN_PROGRESS_ONLY = 520813;
    /** 项目尚未设置里程碑，不能申请完结。 */
    public static final int CODE_COMPLETE_MILESTONE_MISSING = 520814;
    /** 存在未完成里程碑，不能申请完结。 */
    public static final int CODE_COMPLETE_MILESTONE_INCOMPLETE = 520815;
    /** 须先完成结题/验收报告类里程碑。 */
    public static final int CODE_COMPLETE_CLOSURE_MILESTONE_REQUIRED = 520816;
    /** 项目成果为空，不能申请完结。 */
    public static final int CODE_COMPLETE_ACHIEVEMENT_EMPTY = 520817;
    /** 预算执行总额超出项目预算，不能申请完结。 */
    public static final int CODE_COMPLETE_BUDGET_EXCEEDED = 520818;
    /** 立项审批流程发起失败。 */
    public static final int CODE_APPROVAL_FLOW_START_FAILED = 520819;
    /** 仅在研状态项目允许申请终止。 */
    public static final int CODE_TERMINATE_IN_PROGRESS_ONLY = 520820;
    /** 项目已处于终态，不能重复终止。 */
    public static final int CODE_TERMINATE_ALREADY_TERMINAL = 520821;
    /** 结题申请前须至少有一条已通过的验收评审申请。 */
    public static final int CODE_COMPLETE_ACCEPTANCE_REQUIRED = 520822;
    /** 正式申报前缺少必配立项材料类型。 */
    public static final int CODE_FORMAL_APPLY_DOC_TYPE_MISSING = 520823;
    /** 正式申报前缺少必传立项材料附件。 */
    public static final int CODE_FORMAL_APPLY_FILES_MISSING = 520824;
    /** 仅已终止状态的项目可恢复在研。 */
    public static final int CODE_RESTORE_REQUIRES_TERMINATED = 520825;
    /** 非项目负责人/创建人/申报人无权操作该项目。 */
    public static final int CODE_PROJECT_OPERATOR_FORBIDDEN = 520826;
    /** 预申报审批流程发起失败。 */
    public static final int CODE_PRE_APPLY_FLOW_START_FAILED = 520827;
    /** 预申报审批尚未办结，禁止提交正式申报。 */
    public static final int CODE_PRE_APPLY_STILL_APPROVING = 520828;
    /** 结题完结审批流程发起失败。 */
    public static final int CODE_CLOSURE_FLOW_START_FAILED = 520829;
    /** 已有进行中的结题完结申请。 */
    public static final int CODE_CLOSURE_PENDING_EXISTS = 520830;
    /** 项目负责人不存在。 */
    public static final int CODE_LEADER_NOT_FOUND = 520831;
    /** 承担部门不存在。 */
    public static final int CODE_UNDERTAKING_DEPT_NOT_FOUND = 520832;
    /** 项目负责人不属于所选承担部门。 */
    public static final int CODE_LEADER_DEPT_MISMATCH = 520833;
    /** 新建标准项目仅允许 C 类。 */
    public static final int CODE_NEW_STANDARD_APPLY_MUST_BE_C = 520834;
    /** 项目赛道非法。 */
    public static final int CODE_PROJECT_KIND_INVALID = 520835;
    /** 项目成员所在部门不存在。 */
    public static final int CODE_MEMBER_DEPT_NOT_FOUND = 520836;
    /** 批量概览一次超过上限。 */
    public static final int CODE_OVERVIEW_BATCH_LIMIT = 520837;
    /** 项目列表导出超过上限。 */
    public static final int CODE_EXPORT_LIST_LIMIT = 520838;

    public static final String CLOSURE_SUBMITTER_FORBIDDEN =
        "仅项目负责人、项目创建人、部门负责人或科研管理员可提交结题申请";
    public static final String CLOSURE_DOC_TYPE_MISSING =
        "结题申请前请先在「项目材料类型」中配置编码 {}（或执行材料类型补数脚本后重试）";
    public static final String CLOSURE_FILES_MISSING =
        "结题申请前请先在「项目材料」中上传：{}";
    public static final String INFO_WRITE_COMPLETED = "项目已完结，禁止修改项目信息";
    public static final String INFO_WRITE_FORMAL = "已进入正式申报阶段，请先撤回或走变更流程后再修改";
    public static final String PROJECT_CATEGORY_INVALID = "项目类别仅支持 A、B、C、O(其他)";
    public static final String DELETE_FORBIDDEN = "无权删除所选项目或数据已不存在";
    public static final String DELETE_DRAFT_ONLY = "仅草稿状态的项目可删除，项目：{}";
    public static final String PRE_APPLY_COMPLETED = "项目已完结，禁止再次提交预申报";
    public static final String PRE_APPLY_DRAFT_ONLY = "仅草稿可提交预申报";
    public static final String FORMAL_APPLY_COMPLETED = "项目已完结，禁止再次提交正式申报";
    public static final String FORMAL_APPLY_PRE_REQUIRED = "请先完成预申报后再提交正式申报";
    public static final String COMPLETE_IN_PROGRESS_ONLY = "仅在研状态项目允许申请完结";
    public static final String COMPLETE_MILESTONE_MISSING = "项目尚未设置里程碑，不能申请完结";
    public static final String COMPLETE_MILESTONE_INCOMPLETE = "存在未完成里程碑，不能申请完结";
    public static final String COMPLETE_CLOSURE_MILESTONE_REQUIRED =
        "请先登记并完成「结题/验收报告」类里程碑后，再申请项目完结（结题）";
    public static final String COMPLETE_ACHIEVEMENT_EMPTY = "项目成果为空，不能申请完结";
    public static final String COMPLETE_BUDGET_EXCEEDED = "预算执行总额超出项目预算，不能申请完结";
    public static final String APPROVAL_FLOW_START_FAILED = "流程服务暂不可用，请稍后重试；若持续失败请联系管理员检查流程定义";
    public static final String TERMINATE_IN_PROGRESS_ONLY = "仅在研状态项目允许申请终止";
    public static final String TERMINATE_ALREADY_TERMINAL = "项目已完结、结题、归档或已终止，不能重复终止";
    public static final String COMPLETE_ACCEPTANCE_REQUIRED =
        "申请项目完结前，须至少有一条已通过的验收评审申请，请先在「验收评审申请」中办理";
    public static final String FORMAL_APPLY_DOC_TYPE_MISSING =
        "正式申报前请先在「项目材料类型」中配置编码 {}（或执行材料类型补数脚本后重试）";
    public static final String FORMAL_APPLY_FILES_MISSING =
        "正式申报材料不完整，请补齐：{}（须含申报表、实施方案、带项目编号的任务书；历史项目可上传合并材料「申报/立项材料」替代）";
    public static final String RESTORE_REQUIRES_TERMINATED = "仅状态为「已终止」的项目可恢复在研";
    public static final String PROJECT_OPERATOR_FORBIDDEN =
        "无权操作该项目：仅项目负责人、项目创建人或申报人可修改/申报";
    public static final String PRE_APPLY_FLOW_START_FAILED =
        "预申报审批流程发起失败，请稍后重试；若持续失败请联系管理员检查流程定义";
    public static final String PRE_APPLY_STILL_APPROVING =
        "预申报审批尚未办结，请先在流程中心完成审批后再提交正式申报";
    public static final String CLOSURE_FLOW_START_FAILED =
        "结题完结审批流程发起失败，请稍后重试；若持续失败请联系管理员检查流程定义";
    public static final String CLOSURE_PENDING_EXISTS = "已有进行中的结题完结申请，请勿重复提交";
    public static final String LEADER_NOT_FOUND = "项目负责人不存在，请重新选择";
    public static final String UNDERTAKING_DEPT_NOT_FOUND = "承担部门不存在，请重新选择";
    public static final String LEADER_DEPT_MISMATCH = "项目负责人不属于所选承担部门，请重新选择";
    public static final String NEW_STANDARD_APPLY_MUST_BE_C = "标准项目新报仅允许 C 类，A/B 类请走升类申报";
    public static final String PROJECT_KIND_INVALID = "项目赛道仅支持 STANDARD、OPEN_TOPIC、COOP_RD";
    public static final String MEMBER_DEPT_NOT_FOUND = "项目成员所在部门不存在，请重新选择";
    public static final String OVERVIEW_BATCH_LIMIT = "批量概览一次最多 {} 个项目";
    public static final String EXPORT_LIST_LIMIT = "导出条数超过 {}，请缩小筛选范围后重试";
    /** 开放性课题提交前缺少必填扩展信息。 */
    public static final int CODE_OPEN_TOPIC_EXT_REQUIRED = 520839;
    /** 合作研发提交前缺少必填扩展信息。 */
    public static final int CODE_COOP_RD_EXT_REQUIRED = 520840;
    /** 正常项目确认归档：当前状态非 COMPLETED。 */
    public static final int CODE_ARCHIVE_COMPLETED_ONLY = 520841;
    /** 正常项目确认归档：历史补录来源不可走本接口。 */
    public static final int CODE_ARCHIVE_HISTORICAL_FORBIDDEN = 520842;
    /** 正常项目确认归档：仅科研管理员或超管。 */
    public static final int CODE_ARCHIVE_CONFIRM_FORBIDDEN = 520843;
    /** 正常项目确认归档：尚无通过的结题审批。 */
    public static final int CODE_ARCHIVE_CLOSURE_NOT_APPROVED = 520844;
    public static final String OPEN_TOPIC_EXT_REQUIRED = "开放性课题须填写开放年度与指南名称后再提交";
    public static final String COOP_RD_EXT_REQUIRED = "合作研发须填写合作单位与合作方式后再提交";
    public static final String ARCHIVE_COMPLETED_ONLY = "仅结题完成（COMPLETED）的正常项目可由科研管理员确认归档";
    public static final String ARCHIVE_HISTORICAL_FORBIDDEN = "历史补录项目请使用历史归档确认接口，不可走正常项目归档";
    public static final String ARCHIVE_CONFIRM_FORBIDDEN = "仅科研管理员或超管可确认正常项目归档";
    public static final String ARCHIVE_CLOSURE_NOT_APPROVED = "结题审批尚未完成，不可确认归档";

    public static ServiceException closureSubmitterForbidden() {
        return new ServiceException(CLOSURE_SUBMITTER_FORBIDDEN, CODE_CLOSURE_SUBMITTER_FORBIDDEN);
    }

    public static ServiceException closureDocTypeMissing(String typeCode) {
        return new ServiceException(
            CLOSURE_DOC_TYPE_MISSING.replace("{}", typeCode),
            CODE_CLOSURE_DOC_TYPE_MISSING);
    }

    public static ServiceException closureFilesMissing(String missingNames) {
        return new ServiceException(
            CLOSURE_FILES_MISSING.replace("{}", missingNames),
            CODE_CLOSURE_FILES_MISSING);
    }

    public static ServiceException infoWriteCompleted() {
        return new ServiceException(INFO_WRITE_COMPLETED, CODE_INFO_WRITE_COMPLETED);
    }

    public static ServiceException infoWriteFormal() {
        return new ServiceException(INFO_WRITE_FORMAL, CODE_INFO_WRITE_FORMAL);
    }

    public static ServiceException projectCategoryInvalid() {
        return new ServiceException(PROJECT_CATEGORY_INVALID, CODE_PROJECT_CATEGORY_INVALID);
    }

    public static ServiceException deleteForbidden() {
        return new ServiceException(DELETE_FORBIDDEN, CODE_DELETE_FORBIDDEN);
    }

    public static ServiceException deleteDraftOnly(String projectName) {
        return new ServiceException(
            DELETE_DRAFT_ONLY.replace("{}", projectName),
            CODE_DELETE_DRAFT_ONLY);
    }

    public static ServiceException preApplyCompleted() {
        return new ServiceException(PRE_APPLY_COMPLETED, CODE_PRE_APPLY_COMPLETED);
    }

    public static ServiceException preApplyDraftOnly() {
        return new ServiceException(PRE_APPLY_DRAFT_ONLY, CODE_PRE_APPLY_DRAFT_ONLY);
    }

    public static ServiceException formalApplyCompleted() {
        return new ServiceException(FORMAL_APPLY_COMPLETED, CODE_FORMAL_APPLY_COMPLETED);
    }

    public static ServiceException formalApplyDocTypeMissing(String typeCode) {
        return new ServiceException(
            FORMAL_APPLY_DOC_TYPE_MISSING.replace("{}", typeCode),
            CODE_FORMAL_APPLY_DOC_TYPE_MISSING);
    }

    public static ServiceException formalApplyFilesMissing(String missingNames) {
        return new ServiceException(
            FORMAL_APPLY_FILES_MISSING.replace("{}", missingNames),
            CODE_FORMAL_APPLY_FILES_MISSING);
    }

    public static ServiceException formalApplyPreRequired() {
        return new ServiceException(FORMAL_APPLY_PRE_REQUIRED, CODE_FORMAL_APPLY_PRE_REQUIRED);
    }

    public static ServiceException completeInProgressOnly() {
        return new ServiceException(COMPLETE_IN_PROGRESS_ONLY, CODE_COMPLETE_IN_PROGRESS_ONLY);
    }

    public static ServiceException completeMilestoneMissing() {
        return new ServiceException(COMPLETE_MILESTONE_MISSING, CODE_COMPLETE_MILESTONE_MISSING);
    }

    public static ServiceException completeMilestoneIncomplete() {
        return new ServiceException(COMPLETE_MILESTONE_INCOMPLETE, CODE_COMPLETE_MILESTONE_INCOMPLETE);
    }

    public static ServiceException completeClosureMilestoneRequired() {
        return new ServiceException(COMPLETE_CLOSURE_MILESTONE_REQUIRED, CODE_COMPLETE_CLOSURE_MILESTONE_REQUIRED);
    }

    public static ServiceException completeAchievementEmpty() {
        return new ServiceException(COMPLETE_ACHIEVEMENT_EMPTY, CODE_COMPLETE_ACHIEVEMENT_EMPTY);
    }

    public static ServiceException completeBudgetExceeded() {
        return new ServiceException(COMPLETE_BUDGET_EXCEEDED, CODE_COMPLETE_BUDGET_EXCEEDED);
    }

    public static ServiceException approvalFlowStartFailed() {
        return new ServiceException(APPROVAL_FLOW_START_FAILED, CODE_APPROVAL_FLOW_START_FAILED);
    }

    public static ServiceException terminateInProgressOnly() {
        return new ServiceException(TERMINATE_IN_PROGRESS_ONLY, CODE_TERMINATE_IN_PROGRESS_ONLY);
    }

    public static ServiceException terminateAlreadyTerminal() {
        return new ServiceException(TERMINATE_ALREADY_TERMINAL, CODE_TERMINATE_ALREADY_TERMINAL);
    }

    public static ServiceException completeAcceptanceRequired() {
        return new ServiceException(COMPLETE_ACCEPTANCE_REQUIRED, CODE_COMPLETE_ACCEPTANCE_REQUIRED);
    }

    public static ServiceException restoreRequiresTerminated() {
        return new ServiceException(RESTORE_REQUIRES_TERMINATED, CODE_RESTORE_REQUIRES_TERMINATED);
    }

    public static ServiceException projectOperatorForbidden() {
        return new ServiceException(PROJECT_OPERATOR_FORBIDDEN, CODE_PROJECT_OPERATOR_FORBIDDEN);
    }

    public static ServiceException preApplyFlowStartFailed() {
        return new ServiceException(PRE_APPLY_FLOW_START_FAILED, CODE_PRE_APPLY_FLOW_START_FAILED);
    }

    public static ServiceException preApplyStillApproving() {
        return new ServiceException(PRE_APPLY_STILL_APPROVING, CODE_PRE_APPLY_STILL_APPROVING);
    }

    public static ServiceException closureFlowStartFailed() {
        return new ServiceException(CLOSURE_FLOW_START_FAILED, CODE_CLOSURE_FLOW_START_FAILED);
    }

    public static ServiceException closurePendingExists() {
        return new ServiceException(CLOSURE_PENDING_EXISTS, CODE_CLOSURE_PENDING_EXISTS);
    }

    public static ServiceException leaderNotFound() {
        return new ServiceException(LEADER_NOT_FOUND, CODE_LEADER_NOT_FOUND);
    }

    public static ServiceException undertakingDeptNotFound() {
        return new ServiceException(UNDERTAKING_DEPT_NOT_FOUND, CODE_UNDERTAKING_DEPT_NOT_FOUND);
    }

    public static ServiceException leaderDeptMismatch() {
        return new ServiceException(LEADER_DEPT_MISMATCH, CODE_LEADER_DEPT_MISMATCH);
    }

    public static ServiceException newStandardApplyMustBeC() {
        return new ServiceException(NEW_STANDARD_APPLY_MUST_BE_C, CODE_NEW_STANDARD_APPLY_MUST_BE_C);
    }

    public static ServiceException projectKindInvalid() {
        return new ServiceException(PROJECT_KIND_INVALID, CODE_PROJECT_KIND_INVALID);
    }

    public static ServiceException memberDeptNotFound() {
        return new ServiceException(MEMBER_DEPT_NOT_FOUND, CODE_MEMBER_DEPT_NOT_FOUND);
    }

    public static ServiceException overviewBatchLimit(int max) {
        return new ServiceException(OVERVIEW_BATCH_LIMIT.replace("{}", String.valueOf(max)), CODE_OVERVIEW_BATCH_LIMIT);
    }

    public static ServiceException exportListLimit(int max) {
        return new ServiceException(EXPORT_LIST_LIMIT.replace("{}", String.valueOf(max)), CODE_EXPORT_LIST_LIMIT);
    }

    public static ServiceException openTopicExtRequired() {
        return new ServiceException(OPEN_TOPIC_EXT_REQUIRED, CODE_OPEN_TOPIC_EXT_REQUIRED);
    }

    public static ServiceException coopRdExtRequired() {
        return new ServiceException(COOP_RD_EXT_REQUIRED, CODE_COOP_RD_EXT_REQUIRED);
    }

    public static ServiceException archiveCompletedOnly() {
        return new ServiceException(ARCHIVE_COMPLETED_ONLY, CODE_ARCHIVE_COMPLETED_ONLY);
    }

    public static ServiceException archiveHistoricalForbidden() {
        return new ServiceException(ARCHIVE_HISTORICAL_FORBIDDEN, CODE_ARCHIVE_HISTORICAL_FORBIDDEN);
    }

    public static ServiceException archiveConfirmForbidden() {
        return new ServiceException(ARCHIVE_CONFIRM_FORBIDDEN, CODE_ARCHIVE_CONFIRM_FORBIDDEN);
    }

    public static ServiceException archiveClosureNotApproved() {
        return new ServiceException(ARCHIVE_CLOSURE_NOT_APPROVED, CODE_ARCHIVE_CLOSURE_NOT_APPROVED);
    }
}
