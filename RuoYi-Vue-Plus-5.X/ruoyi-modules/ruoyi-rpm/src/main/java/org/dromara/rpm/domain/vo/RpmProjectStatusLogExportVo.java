package org.dromara.rpm.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 项目变更履历 Excel 导出行
 */
@Data
@ExcelIgnoreUnannotated
public class RpmProjectStatusLogExportVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ExcelProperty(value = "项目ID")
    private Long projectId;

    @ExcelProperty(value = "变更类型")
    private String changeType;

    @ExcelProperty(value = "字段编码")
    private String fieldCode;

    @ExcelProperty(value = "变更前值")
    private String beforeValue;

    @ExcelProperty(value = "变更后值")
    private String afterValue;

    @ExcelProperty(value = "变更说明")
    private String changeReason;

    @ExcelProperty(value = "操作人用户ID")
    private Long operatorId;

    @ExcelProperty(value = "操作时间")
    private String operateTimeStr;
}
