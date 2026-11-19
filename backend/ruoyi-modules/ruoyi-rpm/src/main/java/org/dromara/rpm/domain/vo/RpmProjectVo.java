package org.dromara.rpm.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.rpm.domain.RpmProject;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 科研项目视图对象
 */
@Data
@AutoMapper(target = RpmProject.class)
public class RpmProjectVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long projectId;

    /**
     * 关联申报计划（来自 rpm_project_apply）
     */
    private Long planId;

    private String projectNo;

    private String projectName;

    private String projectCategory;

    private String projectKind;

    private String subjectAttribute;

    private String applyStatus;

    private String projectStatus;

    private Long leaderUserId;

    @Translation(type = TransConstant.USER_ID_TO_NICKNAME, mapper = "leaderUserId")
    private String leaderNickName;

    private Long applicantUserId;

    private String applicantName;

    private Long undertakingDeptId;

    @Translation(type = TransConstant.DEPT_ID_TO_NAME, mapper = "undertakingDeptId")
    private String undertakingDeptName;

    private String reportingUnit;

    private String partnerDeptIds;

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

    /** 录入来源 SYSTEM / HISTORICAL */
    private String entrySource;

    private Date archiveConfirmTime;

    private Long archiveConfirmBy;

    @Translation(type = TransConstant.USER_ID_TO_NICKNAME, mapper = "archiveConfirmBy")
    private String archiveConfirmByName;

    private Date createTime;

    private Long createBy;

    @Translation(type = TransConstant.USER_ID_TO_NICKNAME, mapper = "createBy")
    private String createByName;

    /**
     * 当前登录用户是否可编辑/申报该项目（仅项目负责人、项目创建人、申报人为 true；
     * 科研管理员 rpm_admin 与超管亦为 true）。用于前端按钮显隐与后端业务校验双保险。
     */
    private Boolean editable;

    /** 当前用户是项目归属人或管理员，可删除该项目。接口另行校验菜单权限和数据范围。 */
    private Boolean deletable;

    /**
     * 项目组主要成员（rpm_project_member）
     */
    private List<RpmProjectMemberVo> memberList;

    private RpmProjectOpenExtVo openExt;

    private RpmProjectCoopExtVo coopExt;
}
