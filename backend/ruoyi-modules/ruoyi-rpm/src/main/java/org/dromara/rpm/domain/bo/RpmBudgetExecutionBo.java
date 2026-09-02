package org.dromara.rpm.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import org.dromara.rpm.domain.RpmBudgetExecution;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 预算执行业务对象
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = RpmBudgetExecution.class, reverseConvertGenerate = false)
public class RpmBudgetExecutionBo extends BaseEntity {

    @NotNull(message = "执行记录主键不能为空", groups = {EditGroup.class})
    private Long executionId;

    @NotNull(message = "项目ID不能为空", groups = {AddGroup.class, EditGroup.class})
    private Long projectId;

    private Long budgetItemId;

    @NotNull(message = "发生金额不能为空", groups = {AddGroup.class, EditGroup.class})
    private BigDecimal amount;

    @NotNull(message = "发生日期不能为空", groups = {AddGroup.class, EditGroup.class})
    private Date occurDate;

    private String voucherNo;

    private String summary;

    private String executionType;

    private Long invoiceRecordId;

    private Long invoiceOssId;

    private String remark;

    /** 变更原因（仅更新时写入履历，不落执行表） */
    private String changeReason;
}
