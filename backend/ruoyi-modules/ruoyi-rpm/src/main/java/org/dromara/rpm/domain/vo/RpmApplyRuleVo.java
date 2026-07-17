package org.dromara.rpm.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.rpm.domain.RpmApplyRule;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

@Data
@AutoMapper(target = RpmApplyRule.class)
public class RpmApplyRuleVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long ruleId;
    private List<String> projectCategories;
    private List<String> applyStages;
    private String ruleCode;
    private String ruleName;
    private String fieldCode;
    private String checkType;
    private String checkExpr;
    private String errorMessage;
    private Integer sortOrder;
    private String status;
    private String remark;
    private Date createTime;
    private Date updateTime;
}
