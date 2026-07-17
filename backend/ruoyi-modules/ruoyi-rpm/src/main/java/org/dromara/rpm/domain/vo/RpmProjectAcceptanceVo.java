package org.dromara.rpm.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.rpm.domain.RpmProjectAcceptance;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 项目验收评审申请 VO
 */
@Data
@AutoMapper(target = RpmProjectAcceptance.class)
public class RpmProjectAcceptanceVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long acceptanceId;

    private Long projectId;

    private String projectName;

    private String projectNo;

    private String applyReason;

    private String attachmentOssIds;

    /**
     * 标准化附件ID列表，便于前端直接消费
     */
    private List<Long> attachmentOssIdList;

    private String acceptanceStatus;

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
