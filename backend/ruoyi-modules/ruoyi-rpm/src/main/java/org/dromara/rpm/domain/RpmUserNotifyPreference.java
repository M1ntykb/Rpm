package org.dromara.rpm.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 用户通知偏好（站内信/SSE 按业务类型开关；无记录 = 开启）
 */
@Data
@TableName("rpm_user_notify_preference")
public class RpmUserNotifyPreference implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private String tenantId;

    private Long userId;

    /** ANNOUNCEMENT / MILESTONE_REMIND / PERIOD_REMIND / BUDGET_WARN / APPROVAL_URGE */
    private String bizType;

    /** 1 接收 0 屏蔽 */
    private String enabled;

    private Date createTime;

    private Date updateTime;
}
