package org.dromara.rpm.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 里程碑临期提醒日志（幂等）
 */
@Data
@TableName("rpm_milestone_remind_log")
public class RpmMilestoneRemindLog implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "log_id")
    private Long logId;

    private String tenantId;

    private Long milestoneId;

    private Long projectId;

    /** 到期前天数：7/3/1 */
    private Integer daysBefore;

    private Date remindTime;

    private Date createTime;

    private Date updateTime;

    private String remark;
}
