package org.dromara.rpm.service.support;

import org.dromara.common.core.exception.ServiceException;

/**
 * 申报配置域统一业务异常（错误码段 {@code 5209xx}：计划 / 规则 / 提交校验）。
 */
public final class RpmApplyConfigErrorMessages {

    private RpmApplyConfigErrorMessages() {
    }

    // --- 申报计划 (520901~520910) ---

    public static final int CODE_PLAN_NOT_FOUND = 520901;
    public static final int CODE_PLAN_DELETE_REFERENCED = 520902;
    public static final int CODE_PLAN_PUBLISH_STATUS_INVALID = 520903;
    public static final int CODE_PLAN_PUBLISH_WINDOW_REQUIRED = 520904;
    public static final int CODE_PLAN_CLOSE_STATUS_INVALID = 520905;
    public static final int CODE_PLAN_DISABLE_STATUS_INVALID = 520906;
    public static final int CODE_PLAN_REOPEN_STATUS_INVALID = 520907;
    public static final int CODE_PLAN_CATEGORY_INVALID = 520908;
    public static final int CODE_PLAN_END_BEFORE_START = 520909;
    public static final int CODE_PLAN_CODE_DUPLICATE = 520910;

    // --- 申报规则 (520911~520917) ---

    public static final int CODE_RULE_NOT_FOUND = 520911;
    public static final int CODE_RULE_CHECK_TYPE_INVALID = 520912;
    public static final int CODE_RULE_CATEGORY_REQUIRED = 520913;
    public static final int CODE_RULE_STAGE_REQUIRED = 520914;
    public static final int CODE_RULE_CODE_DUPLICATE = 520915;
    public static final int CODE_RULE_CATEGORY_INVALID = 520916;
    public static final int CODE_RULE_STAGE_INVALID = 520917;

    // --- 申报提交校验 (520921~520923) ---

    public static final int CODE_VALIDATION_PLAN_NOT_SELECTED = 520921;
    public static final int CODE_VALIDATION_PLAN_MISSING = 520922;
    public static final int CODE_VALIDATION_FAILED = 520923;
    public static final int CODE_PLAN_PURPOSE_INVALID = 520924;

    public static final String PLAN_NOT_FOUND = "申报计划不存在";
    public static final String PLAN_DELETE_REFERENCED = "计划已被项目引用，无法删除，计划ID：{}";
    public static final String PLAN_PUBLISH_STATUS_INVALID = "仅草稿/停用状态可发布";
    public static final String PLAN_PUBLISH_WINDOW_REQUIRED = "请先维护申报时间窗口后再发布";
    public static final String PLAN_CLOSE_STATUS_INVALID = "仅已发布状态可截止";
    public static final String PLAN_DISABLE_STATUS_INVALID = "仅草稿/已发布状态可停用";
    public static final String PLAN_REOPEN_STATUS_INVALID = "仅停用状态可恢复为草稿";
    public static final String PLAN_CATEGORY_INVALID = "项目类别仅支持 A、B、C、O(其他)";
    public static final String PLAN_END_BEFORE_START = "申报截止时间不能早于开始时间";
    public static final String PLAN_CODE_DUPLICATE = "计划编号已存在：{}";

    public static final String RULE_NOT_FOUND = "申报规则不存在";
    public static final String RULE_CHECK_TYPE_INVALID =
        "校验类型无效，允许：[REQUIRED, MIN, MAX, RANGE, REGEX, ENUM, MATERIAL_REQUIRED]";
    public static final String RULE_CATEGORY_REQUIRED = "项目类别不能为空";
    public static final String RULE_STAGE_REQUIRED = "适用阶段不能为空";
    public static final String RULE_CODE_DUPLICATE = "规则编码已存在：{}";
    public static final String RULE_CATEGORY_INVALID = "项目类别仅支持 A、B、C、O(其他)";
    public static final String RULE_STAGE_INVALID = "适用阶段仅支持 1（预申报）或 2（正式申报）";

    public static final String VALIDATION_PLAN_NOT_SELECTED = "请先选择并保存申报计划后再提交";
    public static final String VALIDATION_PLAN_MISSING = "申报计划不存在或已删除";
    public static final String VALIDATION_FAILED_SUFFIX = "（共 {} 项未通过，详见校验日志）";
    public static final String PLAN_PURPOSE_INVALID = "计划用途仅支持 NEW_APPLY、UPGRADE、OPEN_TOPIC、COOP_RD";

    public static ServiceException planNotFound() {
        return new ServiceException(PLAN_NOT_FOUND, CODE_PLAN_NOT_FOUND);
    }

    public static ServiceException planDeleteReferenced(Long planId) {
        return new ServiceException(
            PLAN_DELETE_REFERENCED.replace("{}", String.valueOf(planId)),
            CODE_PLAN_DELETE_REFERENCED);
    }

    public static ServiceException planPublishStatusInvalid() {
        return new ServiceException(PLAN_PUBLISH_STATUS_INVALID, CODE_PLAN_PUBLISH_STATUS_INVALID);
    }

    public static ServiceException planPublishWindowRequired() {
        return new ServiceException(PLAN_PUBLISH_WINDOW_REQUIRED, CODE_PLAN_PUBLISH_WINDOW_REQUIRED);
    }

    public static ServiceException planCloseStatusInvalid() {
        return new ServiceException(PLAN_CLOSE_STATUS_INVALID, CODE_PLAN_CLOSE_STATUS_INVALID);
    }

    public static ServiceException planDisableStatusInvalid() {
        return new ServiceException(PLAN_DISABLE_STATUS_INVALID, CODE_PLAN_DISABLE_STATUS_INVALID);
    }

    public static ServiceException planReopenStatusInvalid() {
        return new ServiceException(PLAN_REOPEN_STATUS_INVALID, CODE_PLAN_REOPEN_STATUS_INVALID);
    }

    public static ServiceException planCategoryInvalid() {
        return new ServiceException(PLAN_CATEGORY_INVALID, CODE_PLAN_CATEGORY_INVALID);
    }

    public static ServiceException planEndBeforeStart() {
        return new ServiceException(PLAN_END_BEFORE_START, CODE_PLAN_END_BEFORE_START);
    }

    public static ServiceException planCodeDuplicate(String planCode) {
        return new ServiceException(
            PLAN_CODE_DUPLICATE.replace("{}", planCode),
            CODE_PLAN_CODE_DUPLICATE);
    }

    public static ServiceException ruleNotFound() {
        return new ServiceException(RULE_NOT_FOUND, CODE_RULE_NOT_FOUND);
    }

    public static ServiceException ruleCheckTypeInvalid() {
        return new ServiceException(RULE_CHECK_TYPE_INVALID, CODE_RULE_CHECK_TYPE_INVALID);
    }

    public static ServiceException ruleCategoryRequired() {
        return new ServiceException(RULE_CATEGORY_REQUIRED, CODE_RULE_CATEGORY_REQUIRED);
    }

    public static ServiceException ruleStageRequired() {
        return new ServiceException(RULE_STAGE_REQUIRED, CODE_RULE_STAGE_REQUIRED);
    }

    public static ServiceException ruleCodeDuplicate(String ruleCode) {
        return new ServiceException(
            RULE_CODE_DUPLICATE.replace("{}", ruleCode),
            CODE_RULE_CODE_DUPLICATE);
    }

    public static ServiceException ruleCategoryInvalid() {
        return new ServiceException(RULE_CATEGORY_INVALID, CODE_RULE_CATEGORY_INVALID);
    }

    public static ServiceException ruleStageInvalid() {
        return new ServiceException(RULE_STAGE_INVALID, CODE_RULE_STAGE_INVALID);
    }

    public static ServiceException validationPlanNotSelected() {
        return new ServiceException(VALIDATION_PLAN_NOT_SELECTED, CODE_VALIDATION_PLAN_NOT_SELECTED);
    }

    public static ServiceException validationPlanMissing() {
        return new ServiceException(VALIDATION_PLAN_MISSING, CODE_VALIDATION_PLAN_MISSING);
    }

    public static ServiceException validationFailed(String summary, int failCount) {
        String suffix = VALIDATION_FAILED_SUFFIX.replace("{}", String.valueOf(failCount));
        return new ServiceException(summary + suffix, CODE_VALIDATION_FAILED);
    }

    public static ServiceException planPurposeInvalid() {
        return new ServiceException(PLAN_PURPOSE_INVALID, CODE_PLAN_PURPOSE_INVALID);
    }
}
