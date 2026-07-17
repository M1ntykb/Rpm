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

    /** 承担部门（与 rpm_project 冗余，数据权限与项目列表一致） */
    private Long undertakingDeptId;

    /** 项目负责人（与 rpm_project 冗余，数据权限与项目列表一致） */
    private Long leaderUserId;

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
