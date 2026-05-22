package org.dromara.rpm.message.impl;

import org.dromara.rpm.message.RpmMessageChannel;
import org.dromara.rpm.message.RpmMessageChannelType;
import org.dromara.rpm.message.RpmMessageDispatchRequest;
import org.springframework.stereotype.Component;

/**
 * 云之家通道占位（待正式 SDK / OpenAPI 对接）。
 */
@Component
public class RpmYunzhijiaMessageChannel implements RpmMessageChannel {

    @Override
    public RpmMessageChannelType type() {
        return RpmMessageChannelType.YUNZHIJIA;
    }

    @Override
    public boolean isAvailable() {
        return false;
    }

    @Override
    public String unavailableReason() {
        return "云之家通道尚未对接 OpenAPI";
    }

    @Override
    public void send(RpmMessageDispatchRequest request) {
        throw new UnsupportedOperationException(unavailableReason());
    }
}
