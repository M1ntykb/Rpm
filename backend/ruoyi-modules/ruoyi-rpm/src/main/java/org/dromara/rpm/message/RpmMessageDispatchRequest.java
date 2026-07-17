package org.dromara.rpm.message;

import lombok.Builder;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 统一消息投递请求。
 */
@Data
@Builder
public class RpmMessageDispatchRequest {

    /** 业务类型，如 RPM_PERIOD_REMIND */
    private String bizType;

    private String subject;

    private String message;

    @Builder.Default
    private List<Long> userIds = new ArrayList<>();
}
