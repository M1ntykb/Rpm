package org.dromara.rpm.domain.bo;

import lombok.Data;

import java.util.Date;

/**
 * 科研项目列表/导出查询对象（FIND-07：与写命令 {@link RpmProjectBo} 分离）。
 * HTTP 查询参数名与历史 {@code RpmProjectBo} 查询字段保持一致。
 */
@Data
public class RpmProjectQueryBo {

    private String projectNo;

    private String projectName;

    private String projectCategory;

    private String projectKind;

    private String subjectAttribute;

    private Long leaderUserId;

    private Long undertakingDeptId;

    /** 查询：申报阶段 */
    private String applyStatusEq;

    /** 查询：排除指定申报阶段（如传 "0" 排除草稿） */
    private String applyStatusNe;

    /** 查询：项目状态 */
    private String projectStatusEq;

    /**
     * 查询：项目状态多选（逗号分隔），如 CLOSED,ARCHIVED；与 {@link #projectStatusEq} 互斥，设置后不走默认排除结题归档
     */
    private String projectStatusIn;

    /** 查询：审批通过开始时间（结题归档筛选） */
    private Date approvePassTimeBegin;

    /** 查询：审批通过结束时间（结题归档筛选） */
    private Date approvePassTimeEnd;

    /** 查询：录入来源 */
    private String entrySourceEq;

    /** 查询：默认排除历史补录草稿（true 时排除 HISTORICAL_DRAFT） */
    private Boolean excludeHistoricalDraft;

    public static RpmProjectQueryBo from(RpmProjectBo bo) {
        RpmProjectQueryBo q = new RpmProjectQueryBo();
        if (bo == null) {
            return q;
        }
        q.setProjectNo(bo.getProjectNo());
        q.setProjectName(bo.getProjectName());
        q.setProjectCategory(bo.getProjectCategory());
        q.setProjectKind(bo.getProjectKind());
        q.setSubjectAttribute(bo.getSubjectAttribute());
        q.setLeaderUserId(bo.getLeaderUserId());
        q.setUndertakingDeptId(bo.getUndertakingDeptId());
        q.setApplyStatusEq(bo.getApplyStatusEq());
        q.setApplyStatusNe(bo.getApplyStatusNe());
        q.setProjectStatusEq(bo.getProjectStatusEq());
        q.setProjectStatusIn(bo.getProjectStatusIn());
        q.setApprovePassTimeBegin(bo.getApprovePassTimeBegin());
        q.setApprovePassTimeEnd(bo.getApprovePassTimeEnd());
        q.setEntrySourceEq(bo.getEntrySourceEq());
        q.setExcludeHistoricalDraft(bo.getExcludeHistoricalDraft());
        return q;
    }
}
