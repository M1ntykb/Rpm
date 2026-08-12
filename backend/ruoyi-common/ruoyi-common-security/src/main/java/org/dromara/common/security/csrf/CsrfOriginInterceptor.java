package org.dromara.common.security.csrf;

import cn.dev33.satoken.stp.StpUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.security.config.properties.SecurityProperties;
import org.dromara.common.security.event.SecurityEventLogger;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.Duration;
import java.util.Map;

/**
 * 对 Cookie 认证的状态变更请求执行同源校验，并覆盖会建立会话的登录入口。
 */
@RequiredArgsConstructor
public class CsrfOriginInterceptor implements HandlerInterceptor {

    private static final String LOGIN_PATH = "/auth/login";
    private static final String FETCH_SITE_HEADER = "Sec-Fetch-Site";

    private final SecurityProperties securityProperties;
    private final SecurityEventLogger securityEventLogger;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (CsrfOriginValidator.isSafeMethod(request.getMethod())) {
            return true;
        }

        String authorization = request.getHeader(StpUtil.getTokenName());
        boolean cookieAuthenticated = StringUtils.isBlank(authorization)
            && CsrfOriginValidator.hasCookieToken(request, StpUtil.getTokenName());
        boolean loginRequest = LOGIN_PATH.equals(pathWithinApplication(request));
        if (!cookieAuthenticated && !loginRequest) {
            return true;
        }

        String source = CsrfOriginValidator.getRequestSource(request);
        // 无浏览器来源头且无 Fetch Metadata 时，视为非浏览器 API 客户端，保留登录兼容性。
        if (loginRequest && StringUtils.isBlank(source) && StringUtils.isBlank(request.getHeader(FETCH_SITE_HEADER))) {
            return true;
        }

        String requestOrigin = CsrfOriginValidator.resolveRequestOrigin(request);
        if (!CsrfOriginValidator.isAllowed(source, requestOrigin, securityProperties.getTrustedOrigins())) {
            // CSRF 拦截属于高信号安全事件：窗口内达到阈值时输出 security_alert 供日志平台告警
            securityEventLogger.alertOnThreshold("csrf_origin_rejected", 20, Duration.ofMinutes(10), Map.of(
                "method", request.getMethod(),
                "path", pathWithinApplication(request),
                "source", StringUtils.blankToDefault(source, "-"),
                "requestOrigin", StringUtils.blankToDefault(requestOrigin, "-")));
            throw new CsrfOriginException("请求来源校验失败");
        }
        return true;
    }

    private static String pathWithinApplication(HttpServletRequest request) {
        String requestUri = request.getRequestURI();
        String contextPath = request.getContextPath();
        return StringUtils.isNotBlank(contextPath) && requestUri.startsWith(contextPath)
            ? requestUri.substring(contextPath.length())
            : requestUri;
    }
}
