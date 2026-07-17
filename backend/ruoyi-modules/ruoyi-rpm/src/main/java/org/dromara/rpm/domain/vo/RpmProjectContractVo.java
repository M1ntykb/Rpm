package org.dromara.rpm.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.rpm.domain.RpmProjectContract;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 项目合同视图
 */
@Data
@ExcelIgnoreUnannotated
@AutoMapper(target = RpmProjectContract.class)
public class RpmProjectContractVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long contractId;

    private Long projectId;

    @ExcelProperty(value = "项目编号")
    private String projectNo;

    @ExcelProperty(value = "项目名称")
    private String projectName;

    private String applicantName;

    private Date applyDate;

    @ExcelProperty(value = "合同编号")
    private String contractNo;

    private String applyDeptName;

    @ExcelProperty(value = "合同名称")
    private String contractName;

    private String legalEntity;

    @ExcelProperty(value = "甲方单位")
    private String partyA;

    @ExcelProperty(value = "乙方单位")
    private String partyB;

    @ExcelProperty(value = "不含税金额(元)")
    private BigDecimal amountExclTax;

    private BigDecimal taxRate;

    @ExcelProperty(value = "含税金额(元)")
    private BigDecimal amountInclTax;

    private String currency;

    private BigDecimal exchangeRate;

    private BigDecimal amountCny;

    @ExcelProperty(value = "合同类型")
    private String contractType;

    @ExcelProperty(value = "合同状态")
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

    private Date createTime;

    private Date updateTime;
}
