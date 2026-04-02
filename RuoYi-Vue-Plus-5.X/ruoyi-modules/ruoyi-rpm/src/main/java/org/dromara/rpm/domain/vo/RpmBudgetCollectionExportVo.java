package org.dromara.rpm.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 经费归集导出行（与预算总览口径一致）
 */
@Data
@ExcelIgnoreUnannotated
public class RpmBudgetCollectionExportVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ExcelProperty(value = "项目ID")
    private Long projectId;

    @ExcelProperty(value = "预算主键")
    private Long budgetId;

    @ExcelProperty(value = "预算名称")
    private String budgetName;

    @ExcelProperty(value = "版本号")
    private Integer versionNo;

    @ExcelProperty(value = "预算状态")
    private String budgetStatus;

    @ExcelProperty(value = "预算总额(元)")
    private BigDecimal budgetTotalAmount;

    @ExcelProperty(value = "明细合计(元)")
    private BigDecimal itemAmountSum;

    @ExcelProperty(value = "已执行(元)")
    private BigDecimal executedAmount;

    @ExcelProperty(value = "执行率(%)")
    private BigDecimal executionRatePercent;
}
