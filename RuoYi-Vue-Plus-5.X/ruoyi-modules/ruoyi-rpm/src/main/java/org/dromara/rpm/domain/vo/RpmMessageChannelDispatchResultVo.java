package org.dromara.rpm.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 单通道消息投递结果（联调测试接口返回）。
 */
@Data
public class RpmMessageChannelDispatchResultVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private String channel;

    private boolean configured;

    private boolean attempted;

    private boolean success;

    private String errorMessage;
}
