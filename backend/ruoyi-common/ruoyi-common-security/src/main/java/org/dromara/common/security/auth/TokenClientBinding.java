package org.dromara.common.security.auth;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.dromara.common.core.utils.StringUtils;

/**
 * Token 中的客户端身份与请求 clientid 的绑定校验。
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class TokenClientBinding {

    /**
     * Header Token 必须携带与签发时一致的 clientid；Cookie 会话在请求未显式携带 clientid 时允许缺省，
     * 一旦请求带了 clientid，仍必须与 Token 中的客户端身份一致。
     */
    public static boolean matchesRequest(String tokenClientId, String headerClientId, String paramClientId,
                                         boolean cookieAuthenticated) {
        if (StringUtils.isBlank(tokenClientId)) {
            return false;
        }
        boolean requestClientMissing = StringUtils.isBlank(headerClientId) && StringUtils.isBlank(paramClientId);
        if (cookieAuthenticated && requestClientMissing) {
            return true;
        }
        return StringUtils.equalsAny(tokenClientId, headerClientId, paramClientId);
    }
}
