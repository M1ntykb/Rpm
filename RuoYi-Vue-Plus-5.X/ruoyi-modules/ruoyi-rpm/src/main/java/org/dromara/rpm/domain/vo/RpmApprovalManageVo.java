package org.dromara.rpm.domain.vo;

import lombok.Data;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 审批管理视图对象
 */
@Data
public class RpmApprovalManageVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long projectId;

    private String projectNo;

    private String projectName;

    private String projectCategory;

    private String applyStatus;

    /**
     * 项目业务状态（如 APPROVING），与申报阶段配合展示流程中项目
     */
    private String projectStatus;

    /**
     * 正式申报若已发起工作流，非超管应走流程中心办理
     */
    private Long flowInstanceId;

    /**
     * PENDING / APPROVED / REJECTED
     */
    private String approveStatus;

    private Long leaderUserId;

    @Translation(type = TransConstant.USER_ID_TO_NICKNAME, mapper = "leaderUserId")
    private String leaderNickName;

    private Long undertakingDeptId;

    @Translation(type = TransConstant.DEPT_ID_TO_NAME, mapper = "undertakingDeptId")
    private String undertakingDeptName;

    private Date formalApplyTime;

    private Date approvalTime;

    /**
     * 最新一条审批的综合意见（结构化字段拼接），便于详情快速浏览
     */
    private String approvalOpinion;

    private String unitOpinion;

    private String committeeOpinion;

    private String committeeDirectorOpinion;

    private String remark;
}
