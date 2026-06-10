package org.dromara.rpm.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 项目过程记录导出行
 */
@Data
@ExcelIgnoreUnannotated
public class RpmProjectProcessTraceExportVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ExcelProperty(value = "项目编号")
    private String projectNo;

    @ExcelProperty(value = "项目名称")
    private String projectName;

    @ExcelProperty(value = "事件类型")
    private String traceType;

    @ExcelProperty(value = "引用ID")
    private Long refId;

    @ExcelProperty(value = "发生时间")
    private String occurTimeStr;

    @ExcelProperty(value = "标题")
    private String title;

    @ExcelProperty(value = "摘要")
    private String summary;

    @ExcelProperty(value = "操作人用户ID")
    private Long operatorUserId;

    @ExcelProperty(value = "操作人昵称")
    private String operatorNickName;
}
