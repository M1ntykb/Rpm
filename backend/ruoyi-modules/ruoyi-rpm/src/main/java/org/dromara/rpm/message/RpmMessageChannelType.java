package org.dromara.rpm.message;

/**
 * RPM 消息通道类型（与配置 rpm.message.period-remind.channels 对齐）。
 */
public enum RpmMessageChannelType {

    SSE,
    WEBHOOK,
    LOG,
    /** 云之家（占位，待正式 SDK 对接） */
    YUNZHIJIA,
    /** 短信（占位，待供应商对接） */
    SMS;

    public static RpmMessageChannelType fromCode(String code) {
        if (code == null || code.isBlank()) {
            return null;
        }
        try {
            return RpmMessageChannelType.valueOf(code.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
