package org.dromara.rpm.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 申报阶段科研项目费用预算表明细 Excel 行
 */
@Data
@ExcelIgnoreUnannotated
public class RpmApplyBudgetExportVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ExcelProperty(value = "项目编号", index = 0)
    private String projectNo;

    @ExcelProperty(value = "项目名称", index = 1)
    private String projectName;

    @ExcelProperty(value = "行号", index = 2)
    private Integer rowNo;

    @ExcelProperty(value = "科目编码", index = 3)
    private String subjectCode;

    @ExcelProperty(value = "费用项目", index = 4)
    private String subjectName;

    @ExcelProperty(value = "预算额(元)", index = 5)
    private BigDecimal amountYuan;

    @ExcelProperty(value = "预算额(万元)", index = 6)
    private BigDecimal amountWan;

    @ExcelProperty(value = "预算依据", index = 7)
    private String remark;
}
