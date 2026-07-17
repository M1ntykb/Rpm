package org.dromara.rpm.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.rpm.domain.RpmProjectApproval;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 项目审批记录（留痕）视图，用于审批管理历史列表
 */
@Data
@AutoMapper(target = RpmProjectApproval.class)
public class RpmProjectApprovalVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long approvalId;

    private Long projectId;

    private String approvalStage;

    private String approvalTitle;

    private String approvalResult;

    private String approvalOpinion;

    private String unitOpinion;

    private String committeeOpinion;

    private String committeeDirectorOpinion;

    private Date approvalTime;

    private Long approverUserId;

    @Translation(type = TransConstant.USER_ID_TO_NICKNAME, mapper = "approverUserId")
    private String approverNickName;

    private String remark;
}
