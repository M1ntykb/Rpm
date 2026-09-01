package org.dromara.rpm.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

@Data
public class RpmProjectCoopExtVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long projectId;

    private String partnerOrgName;

    private String partnerContact;

    private String cooperationMode;

    private String ipArrangement;

    private BigDecimal selfFunding;

    private BigDecimal partnerFunding;

    private String agreementOssIds;
}
