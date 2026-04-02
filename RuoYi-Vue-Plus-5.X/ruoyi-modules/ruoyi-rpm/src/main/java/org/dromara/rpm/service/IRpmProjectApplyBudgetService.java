package org.dromara.rpm.service;

import org.dromara.rpm.domain.bo.RpmProjectApplyBudgetSaveBo;
import org.dromara.rpm.domain.vo.RpmProjectApplyBudgetVo;

import jakarta.servlet.http.HttpServletResponse;

/**
 * 申报阶段经费预算（与正式在研经费共用 rpm_project_budget / _item）
 */
public interface IRpmProjectApplyBudgetService {

    RpmProjectApplyBudgetVo getApplyBudget(Long projectId);

    Boolean saveApplyBudget(RpmProjectApplyBudgetSaveBo bo);

    /**
     * 导出当前项目的申报经费预算表明细 Excel（与表单/接口口径一致，金额以「元」存表，同时导出万元列）
     */
    void exportApplyBudget(Long projectId, HttpServletResponse response);
}
