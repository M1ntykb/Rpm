package org.dromara.rpm.service.support;

import org.dromara.common.core.exception.ServiceException;

/**
 * 项目状态守卫统一业务异常（错误码段 {@code 5207xx}）。
 *
 * <p>项目不存在复用 {@link RpmApprovalErrorMessages#projectNotFound()}（520109）。</p>
 */
public final class RpmProjectGuardErrorMessages {

    private RpmProjectGuardErrorMessages() {
    }

    /** 当前项目未进入在研状态，无法执行在研业务操作。 */
    public static final int CODE_NOT_IN_PROGRESS = 520701;
    /** 当前项目状态不可查询在研业务数据。 */
    public static final int CODE_IN_RESEARCH_READ_FORBIDDEN = 520702;
    /** 项目已完结，禁止新增/修改/删除在研业务数据。 */
    public static final int CODE_IN_RESEARCH_WRITE_FORBIDDEN = 520703;
    /** 草稿项目不可发起状态变更申请。 */
    public static final int CODE_STATUS_REQUEST_DRAFT = 520704;
    /** 项目已结题/归档，不再受理状态变更申请。 */
    public static final int CODE_STATUS_REQUEST_TERMINAL = 520705;
    /** 项目状态已变化，无法完成本次变更。 */
    public static final int CODE_STATUS_APPLY_STALE = 520706;
    /** 不允许的状态变更路径。 */
    public static final int CODE_STATUS_TRANSITION_INVALID = 520707;
    /** 项目已完结，无法查看申报经费预算。 */
    public static final int CODE_APPLY_BUDGET_READ_COMPLETED = 520708;
    /** 仅筹备、立项审批中或在研项目可查看申报经费预算。 */
    public static final int CODE_APPLY_BUDGET_READ_STAGE = 520709;
    /** 已进入正式申报阶段，申报经费预算不可修改。 */
    public static final int CODE_APPLY_BUDGET_WRITE_FORMAL = 520710;
    /** 已结题或归档项目不可上传、修改或删除项目材料。 */
    public static final int CODE_PROJECT_FILE_WRITE_FORBIDDEN = 520711;

    public static final String NOT_IN_PROGRESS = "当前项目未进入在研状态，无法执行在研业务操作";
    public static final String IN_RESEARCH_READ_FORBIDDEN = "当前项目状态不可查询在研业务数据";
    public static final String IN_RESEARCH_WRITE_FORBIDDEN = "项目已完结，禁止新增/修改/删除在研业务数据";
    public static final String STATUS_REQUEST_DRAFT = "草稿项目不可发起状态变更申请";
    public static final String STATUS_REQUEST_TERMINAL = "项目已结题/归档，不再受理状态变更申请";
    public static final String STATUS_APPLY_STALE = "项目状态已变化，无法完成本次变更，请刷新后重审";
    public static final String STATUS_TRANSITION_INVALID = "不允许的状态变更路径";
    public static final String APPLY_BUDGET_READ_COMPLETED = "项目已完结，无法查看申报经费预算";
    public static final String APPLY_BUDGET_READ_STAGE = "仅筹备、立项审批中或在研项目可查看申报经费预算";
    public static final String APPLY_BUDGET_WRITE_FORMAL = "已进入正式申报阶段，申报经费预算不可修改";
    public static final String PROJECT_FILE_WRITE_FORBIDDEN = "已结题或归档项目不可上传、修改或删除项目材料";

    public static ServiceException notInProgress() {
        return new ServiceException(NOT_IN_PROGRESS, CODE_NOT_IN_PROGRESS);
    }

    public static ServiceException inResearchReadForbidden() {
        return new ServiceException(IN_RESEARCH_READ_FORBIDDEN, CODE_IN_RESEARCH_READ_FORBIDDEN);
    }

    public static ServiceException inResearchWriteForbidden() {
        return new ServiceException(IN_RESEARCH_WRITE_FORBIDDEN, CODE_IN_RESEARCH_WRITE_FORBIDDEN);
    }

    public static ServiceException statusRequestDraft() {
        return new ServiceException(STATUS_REQUEST_DRAFT, CODE_STATUS_REQUEST_DRAFT);
    }

    public static ServiceException statusRequestTerminal() {
        return new ServiceException(STATUS_REQUEST_TERMINAL, CODE_STATUS_REQUEST_TERMINAL);
    }

    public static ServiceException statusApplyStale() {
        return new ServiceException(STATUS_APPLY_STALE, CODE_STATUS_APPLY_STALE);
    }

    public static ServiceException statusTransitionInvalid() {
        return new ServiceException(STATUS_TRANSITION_INVALID, CODE_STATUS_TRANSITION_INVALID);
    }

    public static ServiceException applyBudgetReadCompleted() {
        return new ServiceException(APPLY_BUDGET_READ_COMPLETED, CODE_APPLY_BUDGET_READ_COMPLETED);
    }

    public static ServiceException applyBudgetReadStage() {
        return new ServiceException(APPLY_BUDGET_READ_STAGE, CODE_APPLY_BUDGET_READ_STAGE);
    }

    public static ServiceException applyBudgetWriteFormal() {
        return new ServiceException(APPLY_BUDGET_WRITE_FORMAL, CODE_APPLY_BUDGET_WRITE_FORMAL);
    }

    public static ServiceException projectFileWriteForbidden() {
        return new ServiceException(PROJECT_FILE_WRITE_FORBIDDEN, CODE_PROJECT_FILE_WRITE_FORBIDDEN);
    }
}
