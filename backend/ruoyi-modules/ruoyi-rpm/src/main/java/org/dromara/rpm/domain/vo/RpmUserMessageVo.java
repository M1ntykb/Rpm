package org.dromara.rpm.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 站内信视图
 */
@Data
public class RpmUserMessageVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long messageId;

    private String bizType;

    private Long bizId;

    private Integer remindSeq;

    private String title;

    private String content;

    private String linkUrl;

    private String readFlag;

    private Date readTime;

    private Date createTime;
}
