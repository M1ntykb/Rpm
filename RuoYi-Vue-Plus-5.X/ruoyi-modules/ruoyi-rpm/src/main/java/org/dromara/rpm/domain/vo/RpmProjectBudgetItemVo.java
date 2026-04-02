package org.dromara.rpm.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.rpm.domain.RpmProjectBudgetItem;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 项目预算明细视图
 */
@Data
@AutoMapper(target = RpmProjectBudgetItem.class)
public class RpmProjectBudgetItemVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long itemId;

    private Long budgetId;

    private String subjectCode;

    private String subjectName;

    private BigDecimal amount;

    private BigDecimal ratioPercent;

    private Integer sortOrder;

    private String remark;

    private Date createTime;

    private Date updateTime;
}
