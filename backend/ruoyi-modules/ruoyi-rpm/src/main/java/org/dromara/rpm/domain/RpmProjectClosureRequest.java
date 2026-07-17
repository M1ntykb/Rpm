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
 * 项目结题完结申请 rpm_project_closure_request
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("rpm_project_closure_request")
public class RpmProjectClosureRequest extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "request_id")
    private Long requestId;

    private Long projectId;

    private Long undertakingDeptId;

    private Long leaderUserId;

    private String applyReason;

    private String requestStatus;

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
