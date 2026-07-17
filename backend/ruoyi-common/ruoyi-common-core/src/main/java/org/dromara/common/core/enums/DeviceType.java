package org.dromara.common.core.enums;

import cn.hutool.http.useragent.UserAgent;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 设备类型
 *
 * @author Lion Li
 */
@Getter
@AllArgsConstructor
public enum DeviceType {

    /**
     * pc端
     */
    PC("pc"),

    /**
     * app端
     */
    APP("app"),

    /**
     * 小程序端
     */
    XCX("xcx"),

    ;

    /**
     * 设备标识
     */
    private final String device;

    /**
     * 根据 User-Agent 解析结果判定设备类型枚举。
     * <p>
     * 仅当操作系统为移动端（Android / iOS / iPhone / iPad / Windows Phone 等）时返回 {@link #APP}，
     * 否则回退 {@link #PC}。用于需要区分 PC / APP / 小程序 三类的场景。
     *
     * @param userAgent hutool 解析的 UserAgent，为空时回退 PC
     * @return 设备类型枚举
     */
    public static DeviceType fromUserAgent(UserAgent userAgent) {
        String dictValue = dictValueFromUserAgent(userAgent);
        return dictValue == null ? PC : APP;
    }

    /**
     * 根据 User-Agent 解析出与字典 {@code sys_device_type} 对齐的设备值。
     * <p>
     * 字典 sys_device_type 的取值为 {@code pc / android / ios / xcx}（注意没有 {@code app}），
     * 因此在线用户列表展示时必须把移动端 OS 映射为 {@code android} 或 {@code ios}，
     * 否则 dict-tag 找不到匹配项会回显原始字符串。
     * <p>
     * 仅当 UA 识别为移动端 OS 时返回 {@code android} / {@code ios}，其余返回 {@code null}
     * （调用方应保留原 sys_client.deviceType，例如 PC web client 的 {@code pc}、小程序 client 的 {@code xcx}）。
     *
     * @param userAgent hutool 解析的 UserAgent
     * @return {@code "android"} / {@code "ios"} / {@code null}
     */
    public static String dictValueFromUserAgent(UserAgent userAgent) {
        if (userAgent == null || userAgent.getOs() == null) {
            return null;
        }
        String os = userAgent.getOs().getName();
        if (os == null) {
            return null;
        }
        String lower = os.toLowerCase();
        if (lower.contains("android") || lower.contains("windows phone") || lower.contains("symbian")) {
            return "android";
        }
        if (lower.contains("iphone") || lower.contains("ios") || lower.contains("ipad")) {
            return "ios";
        }
        // hutool 对部分移动端 UA 的 OS 识别失败，但 UA 文本里仍带 Mobile 标记，兜底归为 android
        if (lower.contains("mobile")) {
            return "android";
        }
        return null;
    }
}
