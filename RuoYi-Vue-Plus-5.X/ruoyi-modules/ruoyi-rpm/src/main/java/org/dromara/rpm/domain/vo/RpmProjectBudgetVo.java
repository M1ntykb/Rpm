package org.dromara.rpm.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.rpm.domain.RpmProjectBudget;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 项目预算主表视图
 */
@Data
@AutoMapper(target = RpmProjectBudget.class)
public class RpmProjectBudgetVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long budgetId;

    private Long projectId;

    /** 列表总览：项目编号（服务层填充） */
    private String projectNo;

    /** 列表总览：项目名称（服务层填充） */
    private String projectName;

    private Integer versionNo;

    private String budgetName;

    private BigDecimal totalAmount;

    private String budgetStatus;

    private Date lockTime;

    private String remark;

    private Date createTime;

    private Date updateTime;
}
