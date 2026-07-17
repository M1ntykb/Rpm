package org.dromara.rpm.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import org.dromara.rpm.domain.RpmProjectChange;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 项目字段变更申请 BO
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = RpmProjectChange.class, reverseConvertGenerate = false)
public class RpmProjectChangeBo extends BaseEntity {

    @NotNull(message = "项目不能为空", groups = {AddGroup.class})
    private Long projectId;

    @NotBlank(message = "申请说明不能为空", groups = {AddGroup.class})
    private String changeContent;

    /** 目标负责人 */
    private Long targetLeaderUserId;

    /** 目标承担部门 */
    private Long targetUndertakingDeptId;

    /** 目标计划截止日期 */
    private Date targetPlanEndDate;

    /** 目标预算总额（元） */
    private BigDecimal targetTotalBudgetAmount;

    /** 目标任务安排（进度安排） */
    private String targetProgressPlan;

    /** 目标项目组成员（申报成员行） */
    private List<RpmProjectMemberBo> targetMemberList;

    /** 是否为超期延期申请（计划截止日已过期时须为 true） */
    private Boolean isOverdueExtension;

    /** 超期延期原因（超期申请时必填） */
    private String overdueReason;

    /**
     * 是否在提交后自动发起工作流（默认 true）。
     * 为 false 时仅写入 APPROVING，可走原 /approve 人工审批（无流程实例时）。
     */
    private Boolean startWorkflow;

    /** 查询筛选：FIELD_CHANGE / COLLECTION_SUBMIT */
    private String changeKind;
}

