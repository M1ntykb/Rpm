package org.dromara.rpm.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import org.dromara.rpm.domain.RpmProject;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 科研项目业务对象
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = RpmProject.class, reverseConvertGenerate = false)
public class RpmProjectBo extends BaseEntity {

    @NotNull(message = "项目主键不能为空", groups = {EditGroup.class})
    private Long projectId;

    private String projectNo;

    @NotBlank(message = "项目名称不能为空", groups = {AddGroup.class, EditGroup.class})
    private String projectName;

    @NotBlank(message = "项目类别不能为空", groups = {AddGroup.class, EditGroup.class})
    private String projectCategory;

    private String subjectAttribute;

    private String applyStatus;

    private String projectStatus;

    @NotNull(message = "负责人不能为空", groups = {AddGroup.class, EditGroup.class})
    private Long leaderUserId;

    private Long applicantUserId;

    private String applicantName;

    @NotNull(message = "承担部门不能为空", groups = {AddGroup.class, EditGroup.class})
    private Long undertakingDeptId;

    private String reportingUnit;

    private Date planStartDate;

    private Date planEndDate;

    private Date applyFillDate;

    private Date actualStartDate;

    private Date actualEndDate;

    private String researchSummary;

    private String backgroundNecessity;

    private String researchFoundation;

    private String progressPlan;

    private String expectedTarget;

    private String technicalRoute;

    private String innovationPoints;

    private String expectedBenefits;

    private String keywords;

    private BigDecimal totalBudgetAmount;

    private BigDecimal appliedBudgetAmount;

    private Long flowInstanceId;

    private Date preApplyTime;

    private Date formalApplyTime;

    private Date approvePassTime;

    private Integer version;

    private String remark;

    private String applyAttachmentOssIds;

    /**
     * 申报计划ID（仅存于 rpm_project_apply，不写入 rpm_project）
     */
    private Long planId;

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

    /**
     * 项目组主要成员（申报表，持久化至 rpm_project_member）
     */
    private List<RpmProjectMemberBo> memberList;
}
