package org.dromara.rpm.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.rpm.domain.RpmApplyPlan;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 申报计划视图
 */
@Data
@AutoMapper(target = RpmApplyPlan.class)
public class RpmApplyPlanVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long planId;

    private String planName;

    private Integer planYear;

    private String planCode;

    private String projectCategory;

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

    private Date createTime;

    private Date updateTime;
}
