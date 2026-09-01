package org.dromara.rpm.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.io.Serial;

/**
 * 开放性课题扩展 rpm_project_open_ext
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("rpm_project_open_ext")
public class RpmProjectOpenExt extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "project_id")
    private Long projectId;

    private Integer openYear;

    private String guideName;

    private String hostUnit;

    private String applicantOrg;

    private String eligibilityNote;

    private String guideOssIds;
}
