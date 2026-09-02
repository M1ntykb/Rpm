package org.dromara.rpm.service.support;

import org.dromara.common.core.exception.ServiceException;

/**
 * 项目里程碑域统一业务异常（错误码段 {@code 5203xx}）。
 */
public final class RpmMilestoneErrorMessages {

    private RpmMilestoneErrorMessages() {
    }

    /** 里程碑不存在。 */
    public static final int CODE_NOT_FOUND = 520301;
    /** 删除时部分里程碑不存在。 */
    public static final int CODE_DELETE_PARTIAL_MISSING = 520302;
    /** 实际完成日期早于计划完成日期。 */
    public static final int CODE_ACTUAL_BEFORE_PLAN = 520303;
    /** 里程碑状态非法。 */
    public static final int CODE_STATUS_INVALID = 520304;
    /** 已完成状态须填写实际完成日期。 */
    public static final int CODE_COMPLETED_REQUIRES_ACTUAL_DATE = 520305;
    /** 非已完成状态不可填写实际完成日期。 */
    public static final int CODE_ACTUAL_DATE_ONLY_WHEN_COMPLETED = 520306;
    /** 前置里程碑无效（不存在/跨项目/指向自身）。 */
    public static final int CODE_PREDECESSOR_INVALID = 520307;
    /** 前置里程碑未完成，禁止标记完成。 */
    public static final int CODE_PREDECESSOR_NOT_COMPLETED = 520308;
    /** 前置依赖存在循环。 */
    public static final int CODE_PREDECESSOR_CYCLE = 520309;

    public static final String NOT_FOUND = "里程碑不存在";
    public static final String DELETE_PARTIAL_MISSING = "里程碑不存在或已删除";
    public static final String ACTUAL_BEFORE_PLAN = "实际完成日期不能早于计划完成日期";
    public static final String STATUS_INVALID = "里程碑状态仅支持 0/1/2/3";
    public static final String COMPLETED_REQUIRES_ACTUAL_DATE = "里程碑状态为已完成时，实际完成日期不能为空";
    public static final String ACTUAL_DATE_ONLY_WHEN_COMPLETED = "仅里程碑状态为已完成时允许填写实际完成日期";
    public static final String PREDECESSOR_INVALID = "前置里程碑无效（须为同项目的其他里程碑）";
    public static final String PREDECESSOR_NOT_COMPLETED = "前置里程碑未完成，不能标记本里程碑为已完成";
    public static final String PREDECESSOR_CYCLE = "里程碑前置依赖存在循环，请调整依赖关系";

    public static ServiceException notFound() {
        return new ServiceException(NOT_FOUND, CODE_NOT_FOUND);
    }

    public static ServiceException deletePartialMissing() {
        return new ServiceException(DELETE_PARTIAL_MISSING, CODE_DELETE_PARTIAL_MISSING);
    }

    public static ServiceException actualBeforePlan() {
        return new ServiceException(ACTUAL_BEFORE_PLAN, CODE_ACTUAL_BEFORE_PLAN);
    }

    public static ServiceException statusInvalid() {
        return new ServiceException(STATUS_INVALID, CODE_STATUS_INVALID);
    }

    public static ServiceException completedRequiresActualDate() {
        return new ServiceException(COMPLETED_REQUIRES_ACTUAL_DATE, CODE_COMPLETED_REQUIRES_ACTUAL_DATE);
    }

    public static ServiceException actualDateOnlyWhenCompleted() {
        return new ServiceException(ACTUAL_DATE_ONLY_WHEN_COMPLETED, CODE_ACTUAL_DATE_ONLY_WHEN_COMPLETED);
    }

    public static ServiceException predecessorInvalid() {
        return new ServiceException(PREDECESSOR_INVALID, CODE_PREDECESSOR_INVALID);
    }

    public static ServiceException predecessorNotCompleted() {
        return new ServiceException(PREDECESSOR_NOT_COMPLETED, CODE_PREDECESSOR_NOT_COMPLETED);
    }

    public static ServiceException predecessorCycle() {
        return new ServiceException(PREDECESSOR_CYCLE, CODE_PREDECESSOR_CYCLE);
    }
}
