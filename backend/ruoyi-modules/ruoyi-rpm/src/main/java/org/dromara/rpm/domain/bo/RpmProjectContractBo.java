package org.dromara.rpm.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import org.dromara.rpm.domain.RpmProjectContract;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 项目合同业务对象
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = RpmProjectContract.class, reverseConvertGenerate = false)
public class RpmProjectContractBo extends BaseEntity {

    @NotNull(message = "合同主键不能为空", groups = {EditGroup.class})
    private Long contractId;

    @NotNull(message = "项目ID不能为空", groups = {AddGroup.class, EditGroup.class})
    private Long projectId;

    private String applicantName;

    private Date applyDate;

    private String contractNo;

    private String applyDeptName;

    @NotBlank(message = "合同名称不能为空", groups = {AddGroup.class, EditGroup.class})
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

    private String stampedUploaded;

    private Long mainOssId;

    private String attachmentOssIds;

    private String remark;

    /** 附件识别：OSS ID 列表（取首个解析） */
    private java.util.List<Long> ossIds;
}
