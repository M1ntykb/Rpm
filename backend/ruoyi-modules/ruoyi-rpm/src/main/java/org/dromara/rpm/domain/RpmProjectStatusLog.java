package org.dromara.rpm.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 项目状态变更履历 rpm_project_status_log
 */
@Data
@TableName("rpm_project_status_log")
public class RpmProjectStatusLog implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "log_id")
    private Long logId;

    private String tenantId;

    private Long projectId;

    private String changeType;

    private String fieldCode;

    private String beforeValue;

    private String afterValue;

    private String changeReason;

    private Long operatorId;

    private Date operateTime;

    private String remark;
}
