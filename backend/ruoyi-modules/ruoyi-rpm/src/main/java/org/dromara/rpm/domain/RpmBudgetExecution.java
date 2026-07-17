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

    /** 承担部门（与 rpm_project 冗余，数据权限与项目列表一致） */
    private Long undertakingDeptId;

    /** 项目负责人（与 rpm_project 冗余，数据权限与项目列表一致） */
    private Long leaderUserId;

    private Long budgetItemId;

    private BigDecimal amount;

    private Date occurDate;

    private String voucherNo;

    private String summary;

    /** DAILY=日常报销 / UNIFIED=统一报销 */
    private String executionType;

    /** 关联发票识别记录 */
    private Long invoiceRecordId;

    /** 发票附件 OSS */
    private Long invoiceOssId;

    private String remark;

    @TableLogic
    private String delFlag;
}
