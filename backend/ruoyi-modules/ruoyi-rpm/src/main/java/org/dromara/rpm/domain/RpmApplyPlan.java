package org.dromara.rpm.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 申报计划 rpm_apply_plan
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("rpm_apply_plan")
public class RpmApplyPlan extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "plan_id")
    private Long planId;

    private String planName;

    private Integer planYear;

    private String planCode;

    private String projectCategory;

    /** NEW_APPLY / UPGRADE / OPEN_TOPIC / COOP_RD */
    private String planPurpose;

    private Long undertakingDeptId;

    private Date publishTime;

    private Date applyStartTime;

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

    @TableLogic
    private String delFlag;
}
