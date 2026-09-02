package org.dromara.rpm.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 审批超时催办日志（幂等：同一申请单每天最多催办一次）
 */
@Data
@TableName("rpm_approval_urge_log")
public class RpmApprovalUrgeLog implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "log_id")
    private Long logId;

    private String tenantId;

    /** TERMINATE / CHANGE / STATUS_REQ / ACCEPTANCE / CLOSURE_REQ / PROJECT_APPLY */
    private String bizType;

    /** 申请单 ID（PROJECT_APPLY 时为项目 ID） */
    private Long bizId;

    /** 催办日期 yyyy-MM-dd */
    private String urgeDate;

    private Date urgeTime;

    private Date createTime;

    private String remark;
}
