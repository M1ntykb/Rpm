package org.dromara.rpm.domain.bo;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 升级申报业务对象
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class RpmProjectUpgradeBo extends BaseEntity {

    @NotNull(message = "升级申请主键不能为空", groups = {EditGroup.class})
    private Long upgradeId;

    @NotNull(message = "项目不能为空", groups = {AddGroup.class})
    private Long projectId;

    @NotBlank(message = "目标类别不能为空", groups = {AddGroup.class, EditGroup.class})
    private String toCategory;

    private Long planId;

    @NotBlank(message = "升级说明不能为空", groups = {AddGroup.class, EditGroup.class})
    private String upgradeReason;

    private String expectedTarget;

    private String progressPlan;

    private Date planEndDate;

    /** 目标总预算（元）；null 表示沿用项目原值。非空时须 >= 0（Bean 校验 + Service 双闸）。 */
    @DecimalMin(value = "0", inclusive = true, message = "升类目标预算不能为负数", groups = {AddGroup.class, EditGroup.class})
    private BigDecimal totalBudgetAmount;

    /** 查询 */
    private String upgradeStatusEq;

    private String fromCategory;
}
