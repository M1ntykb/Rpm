package org.dromara.rpm.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.io.Serial;
import java.util.Date;

/**
 * RPM 公告通知
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("rpm_notice")
public class RpmNotice extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "notice_id")
    private Long noticeId;

    private String title;

    private String content;

    /** NOTICE / ANNOUNCEMENT */
    private String noticeType;

    /** DRAFT / PUBLISHED / CLOSED */
    private String status;

    private Date publishTime;

    private Long publisherUserId;

    private String remark;

    @TableLogic
    private String delFlag;
}
