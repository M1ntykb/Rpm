package org.dromara.rpm.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 月度/阶段填报提醒日志（幂等用）
 */
@Data
@TableName("rpm_project_period_remind_log")
public class RpmProjectPeriodRemindLog implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "log_id")
    private Long logId;

    private String tenantId;

    private Long projectId;

    /** YYYY-MM */
    private String bizYearMonth;

    /** 1首次提醒 2二次提醒 */
    private Integer remindSeq;

    private Date remindTime;

    private Date createTime;

    private Date updateTime;

    private String remark;
}

