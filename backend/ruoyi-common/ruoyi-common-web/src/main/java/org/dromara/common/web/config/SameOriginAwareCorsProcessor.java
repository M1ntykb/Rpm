package org.dromara.common.web.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.Nullable;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.DefaultCorsProcessor;

import java.io.IOException;

/**
 * 反代/Vite 代理后 Host 会变成后端端口，但浏览器 Origin 仍是前端地址。
 * 此时按 {@code X-Forwarded-*} 判断同源，避免空 CORS 白名单把登录 POST 打成 403。
 */
public class SameOriginAwareCorsProcessor extends DefaultCorsProcessor {

    @Override
    public boolean processRequest(@Nullable CorsConfiguration config,
                                  HttpServletRequest request,
                                  HttpServletResponse response) throws IOException {
        if (CorsOriginPolicy.isSameOrigin(request)) {
            return true;
        }
        return super.processRequest(config, request, response);
    }
}
