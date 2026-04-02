package org.dromara.rpm.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.io.Serial;
import java.util.Date;

/**
 * 项目与申报计划关联 rpm_project_apply
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("rpm_project_apply")
public class RpmProjectApply extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "apply_id")
    private Long applyId;

    private Long projectId;

    private Long planId;

    private String applyBatchNo;

    private Integer submitCount;

    private Date latestSubmitTime;

    private String latestSubmitStage;

    private String applyChannel;

    private String remark;

    @TableLogic
    private String delFlag;
}
