package org.dromara.rpm.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 合作研发扩展
 */
@Data
public class RpmProjectCoopExtBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private String partnerOrgName;

    private String partnerContact;

    private String cooperationMode;

    private String ipArrangement;

    private BigDecimal selfFunding;

    private BigDecimal partnerFunding;

    private String agreementOssIds;
}
