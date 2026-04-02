package org.dromara.rpm.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.core.validate.QueryGroup;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import org.dromara.rpm.domain.RpmProjectBudget;

import java.util.Date;

/**
 * 项目预算主表业务对象
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = RpmProjectBudget.class, reverseConvertGenerate = false)
public class RpmProjectBudgetBo extends BaseEntity {

    @NotNull(message = "预算主键不能为空", groups = {EditGroup.class})
    private Long budgetId;

    @NotNull(message = "项目ID不能为空", groups = {QueryGroup.class, AddGroup.class, EditGroup.class})
    private Long projectId;

    private Integer versionNo;

    private String budgetName;

    /** 0草稿 1已提交 2已锁定 3已变更作废 */
    private String budgetStatus;

    private Date lockTime;

    private String remark;
}
