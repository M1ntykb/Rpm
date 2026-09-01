package org.dromara.rpm.service;

import org.dromara.rpm.domain.RpmApplyPlan;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectApply;

/**
 * 申报计划窗口 + 分类规则校验
 */
public interface IRpmApplyValidationService {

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
     * 升级申报计划窗口：用途必须是 UPGRADE，类别对齐目标类别。
     */
    void validateUpgradePlan(RpmApplyPlan plan, RpmProject project, String toCategory);
}
