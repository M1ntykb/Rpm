package org.dromara.rpm.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 科研项目发票识别记录
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("rpm_invoice_record")
public class RpmInvoiceRecord extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "invoice_id")
    private Long invoiceId;

    private Long projectId;

    private Long undertakingDeptId;

    private Long leaderUserId;

    private Long budgetExecutionId;

    private Long ossId;

    private String invoiceType;

    private String invoiceCode;

    private String invoiceNumber;

    private Date invoiceDate;

    private String checkCode;

    private BigDecimal taxAmount;

    private BigDecimal amountWithTax;

    private String buyerName;

    private String sellerName;

    /** 账单分类：申报经费预算表科目编码（叶子科目） */
    private String subjectCode;

    /** 账单分类科目名称（冗余展示） */
    private String subjectName;

    /** 摘要/费用说明（报销单摘要、收据 description） */
    private String summary;

    /** 币别，默认 CNY */
    private String currency;

    /** 支付方式（如 Alipay、对公转账） */
    private String paymentMethod;

    /** 报销/申请部门 */
    private String deptName;

    /** UPLOAD / OCR / XML / EXTERNAL */
    private String collectMethod;

    /** SUCCESS / PARTIAL / FAILED */
    private String parseStatus;

    private String parseMessage;

    private String rawText;

    private String remark;

    @TableLogic
    private String delFlag;
}
