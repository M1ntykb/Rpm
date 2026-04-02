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
 * 项目预算主表
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("rpm_project_budget")
public class RpmProjectBudget extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "budget_id")
    private Long budgetId;

    private Long projectId;

    private Integer versionNo;

    private String budgetName;

    private BigDecimal totalAmount;

    /** 0草稿 1已提交 2已锁定 3已变更作废 */
    private String budgetStatus;

    private Date lockTime;

    private String remark;

    @TableLogic
    private String delFlag;
}
