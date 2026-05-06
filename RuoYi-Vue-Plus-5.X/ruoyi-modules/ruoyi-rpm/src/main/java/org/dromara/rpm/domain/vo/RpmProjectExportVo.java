package org.dromara.rpm.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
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

    @ExcelProperty(value = "项目编号", index = 1)
    private String projectNo;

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

    @ExcelProperty(value = "填报单位", index = 10)
    private String reportingUnit;

    @ExcelProperty(value = "计划开始", index = 11)
    private Date planStartDate;

    @ExcelProperty(value = "计划结束", index = 12)
    private Date planEndDate;

    @ExcelProperty(value = "填报日期", index = 13)
    private Date applyFillDate;

    @ExcelProperty(value = "项目总经费(元)", index = 14)
    private BigDecimal totalBudgetAmount;

    @ExcelProperty(value = "申请经费(元)", index = 15)
    private BigDecimal appliedBudgetAmount;

    @ExcelProperty(value = "预申报时间", index = 16)
    private Date preApplyTime;

    @ExcelProperty(value = "正式申报时间", index = 17)
    private Date formalApplyTime;

    @ExcelProperty(value = "立项通过时间", index = 18)
    private Date approvePassTime;

    @ExcelProperty(value = "创建时间", index = 19)
    private Date createTime;
}
