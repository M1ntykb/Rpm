package org.dromara.rpm.domain.convert;

import org.dromara.rpm.domain.bo.RpmApplyFormBudgetLineBo;
import org.dromara.rpm.domain.bo.RpmProjectMemberBo;
import org.dromara.rpm.domain.vo.RpmApplyFormBudgetLineVo;
import org.dromara.rpm.domain.vo.RpmApplyFormMemberVo;

import java.util.ArrayList;
import java.util.List;

/**
 * 申报表解析内部工作模型（*Bo）与输出 VO 的显式转换（FIND-08）。
 */
public final class RpmApplyFormParseConvert {

    private RpmApplyFormParseConvert() {
    }

    public static List<RpmApplyFormMemberVo> toMemberVos(List<RpmProjectMemberBo> rows) {
        if (rows == null || rows.isEmpty()) {
            return new ArrayList<>();
        }
        List<RpmApplyFormMemberVo> out = new ArrayList<>(rows.size());
        for (RpmProjectMemberBo row : rows) {
            RpmApplyFormMemberVo vo = toMemberVo(row);
            if (vo != null) {
                out.add(vo);
            }
        }
        return out;
    }

    public static RpmApplyFormMemberVo toMemberVo(RpmProjectMemberBo row) {
        if (row == null) {
            return null;
        }
        RpmApplyFormMemberVo vo = new RpmApplyFormMemberVo();
        vo.setName(row.getName());
        vo.setGender(row.getGender());
        vo.setAge(row.getAge());
        vo.setEducation(row.getEducation());
        vo.setMajor(row.getMajor());
        vo.setTitle(row.getTitle());
        vo.setPosition(row.getPosition());
        vo.setProjectRole(row.getProjectRole());
        vo.setDeptId(row.getDeptId());
        return vo;
    }

    public static List<RpmProjectMemberBo> toMemberBos(List<RpmApplyFormMemberVo> rows) {
        if (rows == null || rows.isEmpty()) {
            return new ArrayList<>();
        }
        List<RpmProjectMemberBo> out = new ArrayList<>(rows.size());
        for (RpmApplyFormMemberVo row : rows) {
            RpmProjectMemberBo bo = toMemberBo(row);
            if (bo != null) {
                out.add(bo);
            }
        }
        return out;
    }

    public static RpmProjectMemberBo toMemberBo(RpmApplyFormMemberVo row) {
        if (row == null) {
            return null;
        }
        RpmProjectMemberBo bo = new RpmProjectMemberBo();
        bo.setName(row.getName());
        bo.setGender(row.getGender());
        bo.setAge(row.getAge());
        bo.setEducation(row.getEducation());
        bo.setMajor(row.getMajor());
        bo.setTitle(row.getTitle());
        bo.setPosition(row.getPosition());
        bo.setProjectRole(row.getProjectRole());
        bo.setDeptId(row.getDeptId());
        return bo;
    }

    public static List<RpmApplyFormBudgetLineVo> toBudgetLineVos(List<RpmApplyFormBudgetLineBo> rows) {
        if (rows == null || rows.isEmpty()) {
            return new ArrayList<>();
        }
        List<RpmApplyFormBudgetLineVo> out = new ArrayList<>(rows.size());
        for (RpmApplyFormBudgetLineBo row : rows) {
            RpmApplyFormBudgetLineVo vo = toBudgetLineVo(row);
            if (vo != null) {
                out.add(vo);
            }
        }
        return out;
    }

    public static RpmApplyFormBudgetLineVo toBudgetLineVo(RpmApplyFormBudgetLineBo row) {
        if (row == null) {
            return null;
        }
        RpmApplyFormBudgetLineVo vo = new RpmApplyFormBudgetLineVo();
        vo.setSubjectCode(row.getSubjectCode());
        vo.setSubjectName(row.getSubjectName());
        vo.setAmountWan(row.getAmountWan());
        vo.setSortOrder(row.getSortOrder());
        vo.setRemark(row.getRemark());
        return vo;
    }

    public static List<RpmApplyFormBudgetLineBo> toBudgetLineBos(List<RpmApplyFormBudgetLineVo> rows) {
        if (rows == null || rows.isEmpty()) {
            return new ArrayList<>();
        }
        List<RpmApplyFormBudgetLineBo> out = new ArrayList<>(rows.size());
        for (RpmApplyFormBudgetLineVo row : rows) {
            RpmApplyFormBudgetLineBo bo = toBudgetLineBo(row);
            if (bo != null) {
                out.add(bo);
            }
        }
        return out;
    }

    public static RpmApplyFormBudgetLineBo toBudgetLineBo(RpmApplyFormBudgetLineVo row) {
        if (row == null) {
            return null;
        }
        RpmApplyFormBudgetLineBo bo = new RpmApplyFormBudgetLineBo();
        bo.setSubjectCode(row.getSubjectCode());
        bo.setSubjectName(row.getSubjectName());
        bo.setAmountWan(row.getAmountWan());
        bo.setSortOrder(row.getSortOrder());
        bo.setRemark(row.getRemark());
        return bo;
    }
}
