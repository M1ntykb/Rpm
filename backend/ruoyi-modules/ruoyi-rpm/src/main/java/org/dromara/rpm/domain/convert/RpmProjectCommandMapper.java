package org.dromara.rpm.domain.convert;

import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.bo.RpmProjectSaveBo;

/**
 * 项目写命令 → 实体白名单映射（FIND-07）。
 * <p>不映射状态、流程、审批时间、录入来源、归档确认、乐观锁版本与审计字段；
 * 运行时不依赖 {@code MapstructUtils}。
 */
public final class RpmProjectCommandMapper {

    private RpmProjectCommandMapper() {
    }

    public static RpmProject toEntity(RpmProjectSaveBo bo) {
        if (bo == null) {
            return null;
        }
        RpmProject p = new RpmProject();
        copyWritable(bo, p);
        return p;
    }

    public static void copyWritable(RpmProjectSaveBo bo, RpmProject p) {
        if (bo == null || p == null) {
            return;
        }
        p.setProjectId(bo.getProjectId());
        p.setProjectName(bo.getProjectName());
        p.setProjectCategory(bo.getProjectCategory());
        p.setProjectKind(bo.getProjectKind());
        p.setSubjectAttribute(bo.getSubjectAttribute());
        p.setLeaderUserId(bo.getLeaderUserId());
        p.setApplicantName(bo.getApplicantName());
        p.setUndertakingDeptId(bo.getUndertakingDeptId());
        p.setReportingUnit(bo.getReportingUnit());
        p.setPlanStartDate(bo.getPlanStartDate());
        p.setPlanEndDate(bo.getPlanEndDate());
        p.setApplyFillDate(bo.getApplyFillDate());
        p.setActualStartDate(bo.getActualStartDate());
        p.setActualEndDate(bo.getActualEndDate());
        p.setResearchSummary(bo.getResearchSummary());
        p.setBackgroundNecessity(bo.getBackgroundNecessity());
        p.setResearchFoundation(bo.getResearchFoundation());
        p.setProgressPlan(bo.getProgressPlan());
        p.setExpectedTarget(bo.getExpectedTarget());
        p.setTechnicalRoute(bo.getTechnicalRoute());
        p.setInnovationPoints(bo.getInnovationPoints());
        p.setExpectedBenefits(bo.getExpectedBenefits());
        p.setKeywords(bo.getKeywords());
        p.setTotalBudgetAmount(bo.getTotalBudgetAmount());
        p.setAppliedBudgetAmount(bo.getAppliedBudgetAmount());
        p.setRemark(bo.getRemark());
        p.setApplyAttachmentOssIds(bo.getApplyAttachmentOssIds());
    }
}
