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
 * 项目状态变更申请 rpm_project_status_request
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("rpm_project_status_request")
public class RpmProjectStatusRequest extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "request_id")
    private Long requestId;

    private Long projectId;

    /** 承担部门（与 rpm_project 冗余，数据权限与项目列表一致） */
    private Long undertakingDeptId;

    /** 项目负责人（与 rpm_project 冗余，数据权限与项目列表一致） */
    private Long leaderUserId;

    private String fromProjectStatus;

    private String toProjectStatus;

    private String applyReason;

    private String attachmentOssIds;

    /** SUBMITTED / APPROVED / REJECTED */
    private String requestStatus;

    private String approveRemark;

    private Long submitUserId;

    private Long approveUserId;

    private Date submitTime;

    private Date finishTime;

    /** 工作流实例 ID（warm-flow，business_id = request_id） */
    private Long flowInstanceId;

    private String remark;

    @TableLogic
    private String delFlag;
}
