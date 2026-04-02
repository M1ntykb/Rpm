package org.dromara.rpm.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 项目状态变更申请 VO
 */
@Data
public class RpmProjectStatusRequestVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long requestId;

    private Long projectId;

    private String projectName;

    private String projectNo;

    private String fromProjectStatus;

    private String toProjectStatus;

    private String applyReason;

    private String attachmentOssIds;

    private String requestStatus;

    private String approveRemark;

    private Long submitUserId;

    private String submitUserName;

    private Long approveUserId;

    private String approveUserName;

    private Date submitTime;

    private Date finishTime;

    /** 流程实例 ID，非空表示需在工作流待办中审批 */
    private Long flowInstanceId;

    private String remark;
}
