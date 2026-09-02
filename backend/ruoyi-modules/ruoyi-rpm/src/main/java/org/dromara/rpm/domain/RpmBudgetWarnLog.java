package org.dromara.rpm.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 预算执行预警日志（幂等）
 */
@Data
@TableName("rpm_budget_warn_log")
public class RpmBudgetWarnLog implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "log_id")
    private Long logId;

    private String tenantId;

    private Long projectId;

    /** 预警类型：RATE=执行率越档 IDLE=连续零执行 */
    private String warnType;

    /** 档位标识：RATE_80 / RATE_100 / IDLE_3M 等 */
    private String warnKey;

    /** 触发时执行率快照（0-100，可超 100） */
    private BigDecimal ratePercent;

    private Date remindTime;

    private Date createTime;

    private Date updateTime;

    private String remark;
}
