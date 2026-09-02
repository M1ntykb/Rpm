package org.dromara.rpm.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import org.dromara.rpm.domain.RpmInvoiceRecord;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 发票识别业务对象
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = RpmInvoiceRecord.class, reverseConvertGenerate = false)
public class RpmInvoiceRecordBo extends BaseEntity {

    @NotNull(message = "发票主键不能为空", groups = {EditGroup.class})
    private Long invoiceId;

    @NotNull(message = "项目ID不能为空", groups = {AddGroup.class, EditGroup.class})
    private Long projectId;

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

    private String subjectCode;

    private String subjectName;

    private String summary;

    private String currency;

    private String paymentMethod;

    private String deptName;

    private String collectMethod;

    private String parseStatus;

    private String parseMessage;

    private String rawText;

    private String remark;

    /** 变更原因（仅更新时写入履历，不落发票表） */
    private String changeReason;

    /** 解析请求：OSS 文件 ID 列表 */
    private List<Long> ossIds;

    /** 入账请求：发票记录 ID 列表 */
    private List<Long> invoiceIds;

    private Long budgetItemId;

    private String executionType;
}
