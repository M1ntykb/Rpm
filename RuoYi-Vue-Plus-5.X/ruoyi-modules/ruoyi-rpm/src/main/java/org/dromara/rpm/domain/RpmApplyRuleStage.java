package org.dromara.rpm.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 申报规则-阶段关系
 */
@Data
@TableName("rpm_apply_rule_stage")
public class RpmApplyRuleStage implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id")
    private Long id;

    private Long ruleId;

    private String tenantId;

    private String applyStage;
}
