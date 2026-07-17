package org.dromara.rpm.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.io.Serial;

/**
 * 申报规则 rpm_apply_rule
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("rpm_apply_rule")
public class RpmApplyRule extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "rule_id")
    private Long ruleId;

    private String projectCategory;

    /** 1预申报 2正式申报 */
    private String applyStage;

    private String ruleCode;

    private String ruleName;

    private String fieldCode;

    private String checkType;

    private String checkExpr;

    private String errorMessage;

    private Integer sortOrder;

    /** 0启用 1停用 */
    private String status;

    private String remark;

    @TableLogic
    private String delFlag;
}
