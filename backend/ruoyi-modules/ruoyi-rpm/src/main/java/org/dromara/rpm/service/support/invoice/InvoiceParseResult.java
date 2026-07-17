package org.dromara.rpm.service.support.invoice;

import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 单张发票解析结果（内存对象，可再落库）。
 */
@Data
public class InvoiceParseResult {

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
    private String collectMethod;
    private String parseStatus;
    private String parseMessage;
    private String rawText;
}
