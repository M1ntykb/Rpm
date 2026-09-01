package org.dromara.rpm.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * 合作研发扩展 rpm_project_coop_ext
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("rpm_project_coop_ext")
public class RpmProjectCoopExt extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "project_id")
    private Long projectId;

    private String partnerOrgName;

    private String partnerContact;

    private String cooperationMode;

    private String ipArrangement;

    private BigDecimal selfFunding;

    private BigDecimal partnerFunding;

    private String agreementOssIds;
}
