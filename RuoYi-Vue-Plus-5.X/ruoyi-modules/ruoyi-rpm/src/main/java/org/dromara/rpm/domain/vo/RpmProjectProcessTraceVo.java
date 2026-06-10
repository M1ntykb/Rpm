package org.dromara.rpm.domain.vo;

import lombok.Data;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 项目过程记录时间线单项（谁在何时做了什么：履历、审批、流程节点及业务登记事件）
 */
@Data
public class RpmProjectProcessTraceVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** STATUS_LOG | APPROVAL | WORKFLOW_TASK | PERIOD_RECORD | PROJECT_FILE | ACHIEVEMENT | BUDGET_EXEC | MILESTONE | STATUS_REQUEST | CHANGE_REQUEST | TERMINATE_REQUEST | ACCEPTANCE_REVIEW | BUDGET_REVISION | ARCHIVE | CLOSURE_APPLY | TERMINATE_RESTORE | TERMINATE_EFFECT */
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
