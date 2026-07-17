package org.dromara.rpm.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.io.Serial;
import java.util.Date;

/**
 * 项目验收评审申请 rpm_project_acceptance
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("rpm_project_acceptance")
public class RpmProjectAcceptance extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "acceptance_id")
    private Long acceptanceId;

    private Long projectId;

    /** 承担部门（与 rpm_project 冗余，数据权限与项目列表一致） */
    private Long undertakingDeptId;

    /** 项目负责人（与 rpm_project 冗余，数据权限与项目列表一致） */
    private Long leaderUserId;

    private String applyReason;

    private String attachmentOssIds;

    /** SUBMITTED / APPROVED / REJECTED */
    private String acceptanceStatus;

    private String approveRemark;

    private Long submitUserId;

    private Long approveUserId;

    private Date submitTime;

    private Date finishTime;

    /** 工作流实例 ID（warm-flow，business_id = acceptance_id） */
    private Long flowInstanceId;

    private String remark;

    @TableLogic
    private String delFlag;
}
