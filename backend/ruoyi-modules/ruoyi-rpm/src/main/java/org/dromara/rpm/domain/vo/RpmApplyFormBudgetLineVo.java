package org.dromara.rpm.domain.vo;

import lombok.Data;
import org.dromara.rpm.domain.bo.RpmApplyFormBudgetLineBo;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 申报表识别结果中的预算明细行（输出契约，不依赖写模型 BO）。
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

    public static RpmApplyFormBudgetLineVo fromBo(RpmApplyFormBudgetLineBo bo) {
        if (bo == null) {
            return null;
        }
        RpmApplyFormBudgetLineVo vo = new RpmApplyFormBudgetLineVo();
        vo.setSubjectCode(bo.getSubjectCode());
        vo.setSubjectName(bo.getSubjectName());
        vo.setAmountWan(bo.getAmountWan());
        vo.setSortOrder(bo.getSortOrder());
        vo.setRemark(bo.getRemark());
        return vo;
    }
}
