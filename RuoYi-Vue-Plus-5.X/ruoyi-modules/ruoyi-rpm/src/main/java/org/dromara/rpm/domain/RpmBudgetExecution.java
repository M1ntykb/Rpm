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
 * 预算执行记录
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("rpm_budget_execution")
public class RpmBudgetExecution extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "execution_id")
    private Long executionId;

    private Long projectId;

    private Long budgetItemId;

    private BigDecimal amount;

    private Date occurDate;

    private String voucherNo;

    private String summary;

    private String remark;

    @TableLogic
    private String delFlag;
}
