package org.dromara.rpm.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.io.Serial;
import java.util.Date;

/**
 * 项目月度/阶段填报
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("rpm_project_period_record")
public class RpmProjectPeriodRecord extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "record_id")
    private Long recordId;

    private Long projectId;

    /** MONTHLY / PHASE */
    private String recordMode;

    /** YYYY-MM */
    @TableField("biz_year_month")
    private String bizYearMonth;

    private String phaseName;

    private Date reportDate;

    private String progressSummary;

    private String equipmentUsage;

    private String personnelNote;

    private String remark;

    @TableLogic
    private String delFlag;
}
