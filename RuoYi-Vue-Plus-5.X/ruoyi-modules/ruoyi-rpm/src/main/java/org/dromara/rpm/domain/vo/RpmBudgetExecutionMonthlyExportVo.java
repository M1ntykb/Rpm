package org.dromara.rpm.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 经费管理-预算执行按月归集导出行
 */
@Data
@ExcelIgnoreUnannotated
public class RpmBudgetExecutionMonthlyExportVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ExcelProperty(value = "项目ID")
    private Long projectId;

    @ExcelProperty(value = "归属年月")
    private String bizYearMonth;

    @ExcelProperty(value = "执行额(元)")
    private BigDecimal executedAmount;

    @ExcelProperty(value = "累计执行额(元)")
    private BigDecimal cumulativeExecutedAmount;

    @ExcelProperty(value = "当年累计执行额(元)")
    private BigDecimal yearCumulativeExecutedAmount;
}

