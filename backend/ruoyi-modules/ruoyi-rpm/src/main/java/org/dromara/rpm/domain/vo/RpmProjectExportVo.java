package org.dromara.rpm.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import cn.idev.excel.annotation.format.DateTimeFormat;
import cn.idev.excel.annotation.write.style.ColumnWidth;
import lombok.Data;
import org.dromara.common.excel.annotation.ExcelDictFormat;
import org.dromara.common.excel.convert.ExcelDictConvert;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 科研项目申报列表 Excel 导出
 */
@Data
@ExcelIgnoreUnannotated
public class RpmProjectExportVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ExcelProperty(value = "项目ID", index = 0)
    private Long projectId;

    @ColumnWidth(22)
    @ExcelProperty(value = "项目编号", index = 1)
    private String projectNo;

    @ColumnWidth(40)
    @ExcelProperty(value = "项目名称", index = 2)
    private String projectName;

    @ExcelProperty(value = "项目类别", index = 3, converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "rpm_project_category")
    private String projectCategory;

    @ExcelProperty(value = "课题属性", index = 4, converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "rpm_subject_attribute")
    private String subjectAttribute;

    @ExcelProperty(value = "申报阶段", index = 5, converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "rpm_apply_status")
    private String applyStatus;

    @ExcelProperty(value = "项目状态", index = 6, converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "rpm_project_status")
    private String projectStatus;

    @ExcelProperty(value = "项目负责人", index = 7)
    private String leaderNickName;

    @ExcelProperty(value = "申报人", index = 8)
    private String applicantName;

    @ExcelProperty(value = "承担部门", index = 9)
    private String undertakingDeptName;

    @ColumnWidth(20)
    @ExcelProperty(value = "填报单位", index = 10)
    private String reportingUnit;

    @ColumnWidth(20)
    @ExcelProperty(value = "计划开始", index = 11)
    @DateTimeFormat("yyyy-MM-dd")
    private Date planStartDate;

    @ColumnWidth(20)
    @ExcelProperty(value = "计划结束", index = 12)
    @DateTimeFormat("yyyy-MM-dd")
    private Date planEndDate;

    @ColumnWidth(20)
    @ExcelProperty(value = "填报日期", index = 13)
    @DateTimeFormat("yyyy-MM-dd")
    private Date applyFillDate;

    @ExcelProperty(value = "项目总经费(元)", index = 14)
    private BigDecimal totalBudgetAmount;

    @ExcelProperty(value = "申请经费(元)", index = 15)
    private BigDecimal appliedBudgetAmount;

    @ColumnWidth(20)
    @ExcelProperty(value = "预申报时间", index = 16)
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private Date preApplyTime;

    @ColumnWidth(20)
    @ExcelProperty(value = "正式申报时间", index = 17)
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private Date formalApplyTime;

    @ColumnWidth(20)
    @ExcelProperty(value = "立项通过时间", index = 18)
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private Date approvePassTime;

    @ColumnWidth(20)
    @ExcelProperty(value = "创建时间", index = 19)
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private Date createTime;
}
