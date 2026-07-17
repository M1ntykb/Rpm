package org.dromara.rpm.service.support.contract;

import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 合同附件识别结果（启发式抽取，后续可按真实模版精调）。
 */
@Data
public class ContractParseResult {

    private Long ossId;
    private String contractNo;
    private String contractName;
    private String partyA;
    private String partyB;
    private String legalEntity;
    private BigDecimal amountExclTax;
    private BigDecimal taxRate;
    private BigDecimal amountInclTax;
    private String currency;
    private Date startDate;
    private Date endDate;
    private Date signDate;
    private String partyAContact;
    private String partyAPhone;
    private String mainClauses;
    private String parseMessage;
    private String rawText;
}
