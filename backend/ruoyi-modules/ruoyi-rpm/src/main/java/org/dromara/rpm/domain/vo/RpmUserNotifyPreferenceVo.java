package org.dromara.rpm.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 用户通知偏好视图
 */
@Data
public class RpmUserNotifyPreferenceVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 业务类型（见 RpmMessageBizTypes） */
    private String bizType;

    /** 是否接收（无设置记录时默认为 true） */
    private Boolean enabled;
}
