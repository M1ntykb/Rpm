package org.dromara.rpm.message;

/**
 * RPM 可插拔消息通道。
 */
public interface RpmMessageChannel {

    RpmMessageChannelType type();

    boolean isAvailable();

    /**
     * 通道不可用时的人类可读原因（available=true 时返回 null）。
     */
    default String unavailableReason() {
        return isAvailable() ? null : "通道不可用";
    }

    void send(RpmMessageDispatchRequest request);
}
