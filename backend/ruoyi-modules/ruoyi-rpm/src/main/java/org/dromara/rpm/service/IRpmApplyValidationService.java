package org.dromara.rpm.service;

import org.dromara.rpm.domain.RpmApplyPlan;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectApply;
import java.util.List;
import java.util.Map;

/**
 * 申报计划窗口 + 分类规则校验
 */
public interface IRpmApplyValidationService {

    /** 只读预检，与提交共用计划及分类规则，不增加提交次数或校验日志。 */
    List<Map<String, String>> preview(RpmProject project, String applyStage);

    /**
     * 预申报前校验（不修改业务数据）
     *
     * @return 关联的申报记录（用于成功后更新提交次数）
     */
    RpmProjectApply validatePreApply(RpmProject project);

    /**
     * 正式申报前校验
     */
    RpmProjectApply validateFormalApply(RpmProject project);

    /**
     * 升级申报计划校验（提交路径）：用途 UPGRADE、类别对齐，并要求申报窗口当前仍开放。
     */
    void validateUpgradePlan(RpmApplyPlan plan, RpmProject project, String toCategory);

    /**
     * 升级申报计划校验。
     *
     * @param requireOpenWindow true=提交时完整窗口校验；false=办结时不要求窗口仍开放，
     *                          仍校验用途/类别/预算上限等不变量
     */
    void validateUpgradePlan(RpmApplyPlan plan, RpmProject project, String toCategory, boolean requireOpenWindow);
}
