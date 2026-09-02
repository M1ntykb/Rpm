package org.dromara.common.core.utils.net;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.dromara.common.core.utils.StringUtils;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;

/**
 * 出站请求 URL 安全校验（SSRF 防护）。
 *
 * <p>在服务端主动向「可配置 URL」发起请求前调用（Webhook 回调、OCR/LLM 侧车等），
 * 防止配置被篡改为云元数据（169.254.169.254）或内网资产地址。</p>
 *
 * <p>已知残留风险：DNS Rebinding（校验时解析为公网、连接时解析为内网）。
 * 高风险场景应改为「解析后直连固定 IP + 校验 TLS SNI」，或在出口侧前置代理白名单。</p>
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class OutboundUrlGuard {

    /**
     * 出站目标策略。
     *
     * @param requireHttps        是否仅允许 HTTPS
     * @param allowLoopback       是否允许环回地址（127.0.0.0/8、::1；本机侧车服务需要）
     * @param allowPrivateNetwork 是否允许私网地址（10/8、172.16/12、192.168/16、fc00::/7）
     */
    public record Policy(boolean requireHttps, boolean allowLoopback, boolean allowPrivateNetwork) {

        /** 对外回调（Webhook）：仅 HTTPS 公网 */
        public static final Policy HTTPS_PUBLIC = new Policy(true, false, false);

        /** 自建内网/本机服务（OCR 推理侧车等）：HTTP/HTTPS，允许环回与私网 */
        public static final Policy INTERNAL_SERVICE = new Policy(false, true, true);

        public Policy withAllowLoopback(boolean value) {
            return new Policy(requireHttps, value, allowPrivateNetwork);
        }

        public Policy withAllowPrivateNetwork(boolean value) {
            return new Policy(requireHttps, allowLoopback, value);
        }
    }

    /**
     * 校验目标 URL，不合法时抛出 IllegalArgumentException。
     *
     * @return 规范化后的 URI（供后续构造请求复用）
     */
    public static URI assertSafe(String rawUrl, Policy policy) {
        if (StringUtils.isBlank(rawUrl)) {
            throw new IllegalArgumentException("出站目标 URL 为空");
        }
        URI uri;
        try {
            uri = URI.create(rawUrl.trim());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("出站目标 URL 无法解析: " + ex.getMessage(), ex);
        }
        String scheme = uri.getScheme();
        if (scheme == null || !(scheme.equalsIgnoreCase("https")
            || (!policy.requireHttps() && scheme.equalsIgnoreCase("http")))) {
            throw new IllegalArgumentException("出站目标仅允许 " + (policy.requireHttps() ? "HTTPS" : "HTTP/HTTPS") + " 协议");
        }
        // 拒绝 userinfo（http://user@host 形式），避免视觉欺骗与凭据外发
        if (uri.getUserInfo() != null) {
            throw new IllegalArgumentException("出站目标 URL 不允许携带用户信息");
        }
        String host = uri.getHost();
        if (StringUtils.isBlank(host)) {
            throw new IllegalArgumentException("出站目标 URL 缺少主机名");
        }
        assertAddressSafe(host, policy);
        return uri;
    }

    private static void assertAddressSafe(String host, Policy policy) {
        final InetAddress[] addresses;
        try {
            // 解析全部记录逐一校验，防止多条 A/AAAA 记录中夹带内网地址
            addresses = InetAddress.getAllByName(host);
        } catch (Exception ex) {
            throw new IllegalArgumentException("出站目标主机名无法解析: " + host, ex);
        }
        if (addresses.length == 0) {
            throw new IllegalArgumentException("出站目标主机名无解析记录: " + host);
        }
        for (InetAddress addr : addresses) {
            // 链路本地（169.254.0.0/16、fe80::/10）= 云元数据通道，任何策略一律拒绝
            if (addr.isAnyLocalAddress() || addr.isLinkLocalAddress() || addr.isMulticastAddress()) {
                throw new IllegalArgumentException("出站目标地址被禁止: " + addr.getHostAddress());
            }
            if (addr.isLoopbackAddress() && !policy.allowLoopback()) {
                throw new IllegalArgumentException("出站目标不允许环回地址: " + addr.getHostAddress());
            }
            if (isPrivateNetwork(addr) && !policy.allowPrivateNetwork()) {
                throw new IllegalArgumentException("出站目标不允许私网地址: " + addr.getHostAddress());
            }
        }
    }

    private static boolean isPrivateNetwork(InetAddress addr) {
        // isSiteLocalAddress 覆盖 IPv4 10/8、172.16/12、192.168/16
        if (addr.isSiteLocalAddress()) {
            return true;
        }
        // 补充 IPv6 unique-local fc00::/7
        if (addr instanceof Inet6Address) {
            byte[] bytes = addr.getAddress();
            return (bytes[0] & 0xFE) == 0xFC;
        }
        return false;
    }
}
