package org.dromara.rpm.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.io.Serial;
import java.util.Date;

/**
 * 项目结题归档
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("rpm_project_closure")
public class RpmProjectClosure extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "closure_id")
    private Long closureId;

    private Long projectId;

    private String closureSummary;

    private Long reportOssId;

    private String acceptanceResult;

    private Date acceptanceDate;

    private String archiveBoxNo;

    private String archiveLocation;

    private Date archiveTime;

    private Long archiveUserId;

    private String digitalArchivePath;

    private String remark;

    private String delFlag;
}
