package org.dromara.rpm.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * RPM 统一站内信收件箱
 */
@Data
@TableName("rpm_user_message")
public class RpmUserMessage implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "message_id")
    private Long messageId;

    private String tenantId;

    private Long userId;

    /** ANNOUNCEMENT / MILESTONE_REMIND / PERIOD_REMIND */
    private String bizType;

    private Long bizId;

    /** 公告为 0；里程碑临期为 7/3/1 */
    private Integer remindSeq;

    private String title;

    private String content;

    private String linkUrl;

    /** 0未读 1已读 */
    private String readFlag;

    private Date readTime;

    private Date createTime;

    private Date updateTime;

    private String remark;
}
