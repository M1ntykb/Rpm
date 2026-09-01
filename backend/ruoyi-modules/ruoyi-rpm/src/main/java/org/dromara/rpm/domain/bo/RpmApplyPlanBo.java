package org.dromara.rpm.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import org.dromara.rpm.domain.RpmApplyPlan;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 申报计划业务对象
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = RpmApplyPlan.class, reverseConvertGenerate = false)
public class RpmApplyPlanBo extends BaseEntity {

    @NotNull(message = "主键不能为空", groups = {EditGroup.class})
    private Long planId;

    @NotBlank(message = "计划名称不能为空", groups = {AddGroup.class, EditGroup.class})
    private String planName;

    @NotNull(message = "计划年度不能为空", groups = {AddGroup.class, EditGroup.class})
    private Integer planYear;

    private String planCode;

    @NotBlank(message = "项目类别不能为空", groups = {AddGroup.class, EditGroup.class})
    private String projectCategory;

    private String planPurpose;

    private Long undertakingDeptId;

    private Date publishTime;

    @NotNull(message = "申报开始时间不能为空", groups = {AddGroup.class, EditGroup.class})
    private Date applyStartTime;

    @NotNull(message = "申报截止时间不能为空", groups = {AddGroup.class, EditGroup.class})
    private Date applyEndTime;

    /** 0草稿 1已发布 2已截止 3已停用 */
    private String planStatus;

    private String canPreApply;

    private String canFormalApply;

    private BigDecimal annualBudgetLimit;

    private BigDecimal singleBudgetLimit;

    private String guideContent;

    private String attachmentOssIds;

    private String remark;

    /** 查询：计划状态 */
    private String planStatusEq;

    /** 查询：计划用途 */
    private String planPurposeEq;
}
