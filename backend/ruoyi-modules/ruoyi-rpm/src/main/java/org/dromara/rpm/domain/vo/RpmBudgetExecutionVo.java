package org.dromara.rpm.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.rpm.domain.RpmBudgetExecution;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 预算执行视图
 */
@Data
@AutoMapper(target = RpmBudgetExecution.class)
public class RpmBudgetExecutionVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long executionId;

    private Long projectId;

    private String projectNo;

    private String projectName;

    private Long budgetItemId;

    private BigDecimal amount;

    private Date occurDate;

    private String voucherNo;

    private String summary;

    private String executionType;

    private Long invoiceRecordId;

    private Long invoiceOssId;

    private String remark;

    private Date createTime;

    private Date updateTime;
}
