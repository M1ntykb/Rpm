package org.dromara.rpm.domain.vo;

import lombok.Data;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 项目流程与留痕时间线单项（聚合 status_log + 审批留痕）
 */
@Data
public class RpmProjectProcessTraceVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** STATUS_LOG | APPROVAL | WORKFLOW_TASK */
    private String traceType;

    private Long refId;

    private Date occurTime;

    private String title;

    private String summary;

    private Long operatorUserId;

    @Translation(type = TransConstant.USER_ID_TO_NICKNAME, mapper = "operatorUserId")
    private String operatorNickName;

    private Long projectId;

    private String projectNo;

    private String projectName;

    /** WORKFLOW_TASK：Warm-Flow 实例 ID，用于前端跳转流程图 */
    private Long flowInstanceId;

    /** WORKFLOW_TASK：是否运行中待办节点 */
    private Boolean workflowWaiting;
}
