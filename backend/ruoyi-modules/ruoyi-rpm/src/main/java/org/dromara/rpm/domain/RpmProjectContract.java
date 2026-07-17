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
 * 科研项目合同台账
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("rpm_project_contract")
public class RpmProjectContract extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "contract_id")
    private Long contractId;

    private Long projectId;

    private Long undertakingDeptId;

    private Long leaderUserId;

    private String applicantName;

    private Date applyDate;

    private String contractNo;

    private String applyDeptName;

    private String contractName;

    private String legalEntity;

    private String partyA;

    private String partyB;

    private BigDecimal amountExclTax;

    private BigDecimal taxRate;

    private BigDecimal amountInclTax;

    private String currency;

    private BigDecimal exchangeRate;

    private BigDecimal amountCny;

    private String contractType;

    private String contractStatus;

    private Date startDate;

    private Date endDate;

    private Date signDate;

    private String partyAContact;

    private String partyAPhone;

    private Integer copies;

    private String mainClauses;

    private String riskAssessment;

    private String reviewOpinionFollowup;

    /** 0否 1是 */
    private String stampedUploaded;

    private Long mainOssId;

    private String attachmentOssIds;

    private String remark;

    @TableLogic
    private String delFlag;
}
