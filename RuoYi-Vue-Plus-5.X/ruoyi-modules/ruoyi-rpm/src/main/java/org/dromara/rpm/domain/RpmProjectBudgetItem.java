package org.dromara.rpm.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * 项目预算明细
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("rpm_project_budget_item")
public class RpmProjectBudgetItem extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "item_id")
    private Long itemId;

    private Long budgetId;

    private String subjectCode;

    private String subjectName;

    private BigDecimal amount;

    private BigDecimal ratioPercent;

    private Integer sortOrder;

    private String remark;

    @TableLogic
    private String delFlag;
}
