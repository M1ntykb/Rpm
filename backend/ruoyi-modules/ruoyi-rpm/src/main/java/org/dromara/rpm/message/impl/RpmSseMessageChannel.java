package org.dromara.rpm.message.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.sse.dto.SseMessageDto;
import org.dromara.common.sse.utils.SseMessageUtils;
import org.dromara.rpm.message.RpmMessageChannel;
import org.dromara.rpm.message.RpmMessageChannelType;
import org.dromara.rpm.message.RpmMessageDispatchRequest;
import org.dromara.rpm.service.IRpmUserNotifyPreferenceService;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * SSE 站内信通道（默认）。发送前按用户通知偏好过滤（业务优化 5.6）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RpmSseMessageChannel implements RpmMessageChannel {

    private final IRpmUserNotifyPreferenceService preferenceService;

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
        // 派发层 bizType 形如 RPM_MILESTONE_REMIND，偏好表键为站内信 bizType（MILESTONE_REMIND）
        String prefBizType = StringUtils.isBlank(request.getBizType())
            ? null
            : request.getBizType().replaceFirst("^RPM_", "");
        List<Long> targetUserIds = request.getUserIds();
        if (StringUtils.isNotBlank(prefBizType)) {
            Set<Long> enabled = preferenceService.filterEnabled(prefBizType, request.getUserIds());
            if (enabled.isEmpty()) {
                return;
            }
            targetUserIds = List.copyOf(enabled);
        }
        SseMessageDto dto = new SseMessageDto();
        dto.setUserIds(targetUserIds);
        dto.setMessage(request.getMessage());
        SseMessageUtils.publishMessage(dto);
    }
}
