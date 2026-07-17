package org.dromara.rpm.message.impl;

import org.dromara.rpm.message.RpmMessageChannel;
import org.dromara.rpm.message.RpmMessageChannelType;
import org.dromara.rpm.message.RpmMessageDispatchRequest;
import org.springframework.stereotype.Component;

/**
 * 短信通道占位（待供应商 SDK 对接）。
 */
@Component
public class RpmSmsMessageChannel implements RpmMessageChannel {

    @Override
    public RpmMessageChannelType type() {
        return RpmMessageChannelType.SMS;
    }

    @Override
    public boolean isAvailable() {
        return false;
    }

    @Override
    public String unavailableReason() {
        return "短信通道尚未对接供应商";
    }

    @Override
    public void send(RpmMessageDispatchRequest request) {
        throw new UnsupportedOperationException(unavailableReason());
    }
}
