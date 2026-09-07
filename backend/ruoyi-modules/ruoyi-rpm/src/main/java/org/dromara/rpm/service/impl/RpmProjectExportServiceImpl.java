package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.dromara.common.excel.utils.ExcelUtil;
import org.dromara.rpm.domain.bo.RpmProjectQueryBo;
import org.dromara.rpm.domain.vo.RpmProjectExportVo;
import org.dromara.rpm.domain.vo.RpmProjectVo;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.service.IRpmProjectExportService;
import org.dromara.rpm.service.support.RpmProjectLifecycleErrorMessages;
import org.dromara.rpm.service.support.RpmProjectQuerySupport;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 项目申报列表导出（从 {@code RpmProjectServiceImpl} 绞杀抽出）。
 */
@RequiredArgsConstructor
@Service
@DS("slave")
public class RpmProjectExportServiceImpl implements IRpmProjectExportService {

    private static final int EXPORT_PROJECT_LIST_MAX_ROWS = 2000;

    private final RpmProjectMapper projectMapper;

    @Override
    public void exportProjectList(RpmProjectQueryBo bo, HttpServletResponse response) {
        long count = projectMapper.selectCount(RpmProjectQuerySupport.buildQueryWrapper(bo));
        if (count > EXPORT_PROJECT_LIST_MAX_ROWS) {
            throw RpmProjectLifecycleErrorMessages.exportListLimit(EXPORT_PROJECT_LIST_MAX_ROWS);
        }
        List<RpmProjectVo> list = projectMapper.selectVoList(RpmProjectQuerySupport.buildQueryWrapper(bo));
        List<RpmProjectExportVo> rows = new ArrayList<>(list.size());
        for (RpmProjectVo v : list) {
            RpmProjectExportVo e = new RpmProjectExportVo();
            e.setProjectId(v.getProjectId());
            e.setProjectNo(v.getProjectNo());
            e.setProjectName(v.getProjectName());
            e.setProjectCategory(v.getProjectCategory());
            e.setSubjectAttribute(v.getSubjectAttribute());
            e.setApplyStatus(v.getApplyStatus());
            e.setProjectStatus(v.getProjectStatus());
            e.setLeaderNickName(v.getLeaderNickName());
            e.setApplicantName(v.getApplicantName());
            e.setUndertakingDeptName(v.getUndertakingDeptName());
            e.setReportingUnit(v.getReportingUnit());
            e.setPlanStartDate(v.getPlanStartDate());
            e.setPlanEndDate(v.getPlanEndDate());
            e.setApplyFillDate(v.getApplyFillDate());
            e.setTotalBudgetAmount(v.getTotalBudgetAmount());
            e.setAppliedBudgetAmount(v.getAppliedBudgetAmount());
            e.setPreApplyTime(v.getPreApplyTime());
            e.setFormalApplyTime(v.getFormalApplyTime());
            e.setApprovePassTime(v.getApprovePassTime());
            e.setCreateTime(v.getCreateTime());
            rows.add(e);
        }
        ExcelUtil.exportExcel(rows, "科研项目申报", RpmProjectExportVo.class, response);
    }
}
