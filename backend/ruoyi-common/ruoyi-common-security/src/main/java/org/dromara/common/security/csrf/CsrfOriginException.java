package org.dromara.common.security.csrf;

/**
 * Cookie 会话请求来源校验失败。
 */
public class CsrfOriginException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public CsrfOriginException(String message) {
        super(message);
    }
}
