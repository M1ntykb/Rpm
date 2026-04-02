package org.dromara.rpm.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.core.validate.QueryGroup;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import org.dromara.rpm.domain.RpmProjectBudgetItem;

import java.math.BigDecimal;

/**
 * 项目预算明细业务对象
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = RpmProjectBudgetItem.class, reverseConvertGenerate = false)
public class RpmProjectBudgetItemBo extends BaseEntity {

    @NotNull(message = "预算明细主键不能为空", groups = {EditGroup.class})
    private Long itemId;

    @NotNull(message = "预算主表ID不能为空", groups = {QueryGroup.class, AddGroup.class, EditGroup.class})
    private Long budgetId;

    private String subjectCode;

    @NotBlank(message = "预算科目名称不能为空", groups = {AddGroup.class, EditGroup.class})
    private String subjectName;

    @NotNull(message = "预算金额不能为空", groups = {AddGroup.class, EditGroup.class})
    private BigDecimal amount;

    private BigDecimal ratioPercent;

    private Integer sortOrder;

    private String remark;
}
