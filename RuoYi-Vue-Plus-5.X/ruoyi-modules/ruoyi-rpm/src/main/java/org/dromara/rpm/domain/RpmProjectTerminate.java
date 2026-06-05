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
 * 项目终止申请 rpm_project_terminate
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("rpm_project_terminate")
public class RpmProjectTerminate extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "terminate_id")
    private Long terminateId;

    private Long projectId;

    private Long undertakingDeptId;

    private Long leaderUserId;

    private String applyReason;

    private String terminateStatus;

    private String approveRemark;

    private Long submitUserId;

    private Long approveUserId;

    private Date submitTime;

    private Date finishTime;

    private Long flowInstanceId;

    private String remark;

    @TableLogic
    private String delFlag;
}
