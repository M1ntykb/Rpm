package org.dromara.rpm.domain.bo;

import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

/**
 * 站内信查询
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class RpmUserMessageBo extends BaseEntity {

    private Long messageId;

    private String bizType;

    /** 0未读 1已读；空则不过滤 */
    private String readFlag;
}
