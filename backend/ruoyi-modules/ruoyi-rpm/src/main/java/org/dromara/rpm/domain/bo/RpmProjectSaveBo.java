package org.dromara.rpm.domain.bo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.rpm.domain.RpmProject;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 科研项目写命令白名单（FIND-07）：仅客户端可写字段。
 * <p>不含申报/项目状态、流程实例、审批时间、录入来源、归档确认、审计字段。
 * 创建/更新共用本类型字段集，校验分组见 {@link RpmProjectCreateBo} / {@link RpmProjectUpdateBo}。
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
@AutoMapper(target = RpmProject.class, reverseConvertGenerate = false)
public class RpmProjectSaveBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "项目主键不能为空", groups = {EditGroup.class})
    private Long projectId;

    /** 草稿阶段允许为空，提交预/正式申报时由 {@link org.dromara.rpm.service.IRpmApplyValidationService} 校验 */
    private String projectName;

    private String projectCategory;

    /** STANDARD / OPEN_TOPIC / COOP_RD */
    private String projectKind;

    private String subjectAttribute;

    private Long leaderUserId;

    private String applicantName;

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

    private String remark;

    private String applyAttachmentOssIds;

    /**
     * 申报计划ID（仅存于 rpm_project_apply，不写入 rpm_project）
     */
    private Long planId;

    /**
     * 项目组主要成员（申报表，持久化至 rpm_project_member）
     */
    private List<RpmProjectMemberBo> memberList;

    private RpmProjectOpenExtBo openExt;

    private RpmProjectCoopExtBo coopExt;
}
