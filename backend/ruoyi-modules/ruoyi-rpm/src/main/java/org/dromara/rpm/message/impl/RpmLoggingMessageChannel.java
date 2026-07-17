package org.dromara.rpm.message.impl;

import lombok.extern.slf4j.Slf4j;
import org.dromara.rpm.message.RpmMessageChannel;
import org.dromara.rpm.message.RpmMessageChannelType;
import org.dromara.rpm.message.RpmMessageDispatchRequest;
import org.springframework.stereotype.Component;

/**
 * 日志通道（联调/占位，不对外发送）。
 */
@Slf4j
@Component
public class RpmLoggingMessageChannel implements RpmMessageChannel {

    @Override
    public RpmMessageChannelType type() {
        return RpmMessageChannelType.LOG;
    }

    @Override
    public boolean isAvailable() {
        return true;
    }

    @Override
    public void send(RpmMessageDispatchRequest request) {
        log.info("[rpm-msg:LOG] bizType={} users={} subject={} message={}",
            request.getBizType(),
            request.getUserIds(),
            request.getSubject(),
            request.getMessage());
    }
}
