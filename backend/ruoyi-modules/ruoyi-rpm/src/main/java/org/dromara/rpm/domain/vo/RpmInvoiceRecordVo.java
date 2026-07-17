package org.dromara.rpm.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.rpm.domain.RpmInvoiceRecord;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 账单上传视图
 */
@Data
@ExcelIgnoreUnannotated
@AutoMapper(target = RpmInvoiceRecord.class)
public class RpmInvoiceRecordVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long invoiceId;

    private Long projectId;

    @ExcelProperty(value = "项目编号")
    private String projectNo;

    @ExcelProperty(value = "项目名称")
    private String projectName;

    private Long budgetExecutionId;

    private Long ossId;

    @ExcelProperty(value = "账单类型")
    private String invoiceType;

    private String invoiceCode;

    @ExcelProperty(value = "账单号码")
    private String invoiceNumber;

    @ExcelProperty(value = "开票日期")
    private Date invoiceDate;

    private String checkCode;

    @ExcelProperty(value = "税额(元)")
    private BigDecimal taxAmount;

    @ExcelProperty(value = "金额")
    private BigDecimal amountWithTax;

    private String buyerName;

    @ExcelProperty(value = "销方/对方名称")
    private String sellerName;

    @ExcelProperty(value = "科目编码")
    private String subjectCode;

    @ExcelProperty(value = "账单分类")
    private String subjectName;

    @ExcelProperty(value = "摘要")
    private String summary;

    @ExcelProperty(value = "币别")
    private String currency;

    @ExcelProperty(value = "支付方式")
    private String paymentMethod;

    @ExcelProperty(value = "部门")
    private String deptName;

    private String collectMethod;

    @ExcelProperty(value = "识别状态")
    private String parseStatus;

    private String parseMessage;

    private String rawText;

    private String remark;

    private Date createTime;

    private Date updateTime;
}
