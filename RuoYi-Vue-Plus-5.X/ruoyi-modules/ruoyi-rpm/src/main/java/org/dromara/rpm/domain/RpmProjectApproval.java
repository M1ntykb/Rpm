package org.dromara.rpm.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.io.Serial;
import java.util.Date;

/**
 * 项目审批记录
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("rpm_project_approval")
public class RpmProjectApproval extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "approval_id")
    private Long approvalId;

    private Long projectId;

    /**
     * PRE_APPLY / FORMAL_APPLY
     */
    private String approvalStage;

    private String approvalTitle;

    private Long flowInstanceId;

    private String nodeCode;

    private Long approverUserId;

    /**
     * 0待处理 1通过 2驳回
     */
    private String approvalResult;

    private String approvalOpinion;

    private String unitOpinion;

    private String committeeOpinion;

    private String committeeDirectorOpinion;

    private Date approvalTime;

    private Integer sortOrder;

    private String remark;

    private String delFlag;
}
