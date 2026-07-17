package org.dromara.rpm.message.impl;

import lombok.extern.slf4j.Slf4j;
import org.dromara.common.sse.dto.SseMessageDto;
import org.dromara.common.sse.utils.SseMessageUtils;
import org.dromara.rpm.message.RpmMessageChannel;
import org.dromara.rpm.message.RpmMessageChannelType;
import org.dromara.rpm.message.RpmMessageDispatchRequest;
import org.springframework.stereotype.Component;

/**
 * SSE 站内信通道（默认）。
 */
@Slf4j
@Component
public class RpmSseMessageChannel implements RpmMessageChannel {

    @Override
    public RpmMessageChannelType type() {
        return RpmMessageChannelType.SSE;
    }

    @Override
    public boolean isAvailable() {
        return Boolean.TRUE.equals(SseMessageUtils.isEnable());
    }

    @Override
    public String unavailableReason() {
        return "SSE 站内信未启用（sse.enabled=false）";
    }

    @Override
    public void send(RpmMessageDispatchRequest request) {
        if (request.getUserIds() == null || request.getUserIds().isEmpty()) {
            return;
        }
        SseMessageDto dto = new SseMessageDto();
        dto.setUserIds(request.getUserIds());
        dto.setMessage(request.getMessage());
        SseMessageUtils.publishMessage(dto);
    }
}
