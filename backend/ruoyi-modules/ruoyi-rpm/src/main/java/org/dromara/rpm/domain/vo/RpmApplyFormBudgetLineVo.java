package org.dromara.rpm.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 申报表识别结果中的预算明细行（万元，JSON 字段名与前端 {@code ApplyBudgetLine} 对齐）。
 */
@Data
public class RpmApplyFormBudgetLineVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private String subjectCode;

    private String subjectName;

    /** 预算额（万元） */
    private BigDecimal amountWan;

    private Integer sortOrder;

    private String remark;
}
