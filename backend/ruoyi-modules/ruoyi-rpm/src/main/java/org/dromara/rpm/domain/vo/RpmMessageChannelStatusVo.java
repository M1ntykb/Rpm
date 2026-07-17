package org.dromara.rpm.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 月度填报提醒 — 消息通道状态（联调/运维可见）。
 */
@Data
public class RpmMessageChannelStatusVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 通道编码，如 SSE / WEBHOOK / LOG */
    private String channel;

    /** 是否已写入 rpm.message.period-remind.channels */
    private boolean configured;

    /** 当前是否可投递 */
    private boolean available;

    /** 不可用时原因说明 */
    private String unavailableReason;
}
