package org.dromara.rpm.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import org.dromara.rpm.domain.RpmApplyRule;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = RpmApplyRule.class, reverseConvertGenerate = false)
public class RpmApplyRuleBo extends BaseEntity {
    @NotNull(message = "主键不能为空", groups = {EditGroup.class})
    private Long ruleId;
    @NotEmpty(message = "项目类别不能为空", groups = {AddGroup.class, EditGroup.class})
    private List<String> projectCategories;
    @NotEmpty(message = "适用阶段不能为空", groups = {AddGroup.class, EditGroup.class})
    private List<String> applyStages;
    @NotBlank(message = "规则编码不能为空", groups = {AddGroup.class, EditGroup.class})
    private String ruleCode;
    @NotBlank(message = "规则名称不能为空", groups = {AddGroup.class, EditGroup.class})
    private String ruleName;
    @NotBlank(message = "字段编码不能为空", groups = {AddGroup.class, EditGroup.class})
    private String fieldCode;
    @NotBlank(message = "校验类型不能为空", groups = {AddGroup.class, EditGroup.class})
    private String checkType;
    private String checkExpr;
    @NotBlank(message = "错误提示不能为空", groups = {AddGroup.class, EditGroup.class})
    private String errorMessage;
    private Integer sortOrder;
    private String status;
    private String remark;
    private String projectCategoryEq;
    private String applyStageEq;
    private String statusEq;
}
