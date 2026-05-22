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
 * 项目填报-人员工时明细
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("rpm_project_period_personnel")
public class RpmProjectPeriodPersonnel extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "line_id")
    private Long lineId;

    private Long recordId;

    private Long projectId;

    private String personName;

    private String roleTitle;

    private BigDecimal workHours;

    private String workContent;

    private Integer sortOrder;

    @TableLogic
    private String delFlag;
}
