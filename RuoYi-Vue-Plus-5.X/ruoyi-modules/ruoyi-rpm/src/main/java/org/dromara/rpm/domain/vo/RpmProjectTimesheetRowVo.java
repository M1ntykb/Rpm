package org.dromara.rpm.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 工时报表行
 */
@Data
@ExcelIgnoreUnannotated
public class RpmProjectTimesheetRowVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long lineId;

    private Long recordId;

    private Long projectId;

    @ExcelProperty(value = "项目编号")
    private String projectNo;

    @ExcelProperty(value = "项目名称")
    private String projectName;

    @ExcelProperty(value = "填报类型")
    private String recordModeLabel;

    @ExcelProperty(value = "归属年月")
    private String bizYearMonth;

    @ExcelProperty(value = "阶段名称")
    private String phaseName;

    @ExcelProperty(value = "人员姓名")
    private String personName;

    @ExcelProperty(value = "角色/职称")
    private String roleTitle;

    @ExcelProperty(value = "工时(小时)")
    private BigDecimal workHours;

    @ExcelProperty(value = "工作内容")
    private String workContent;
}
