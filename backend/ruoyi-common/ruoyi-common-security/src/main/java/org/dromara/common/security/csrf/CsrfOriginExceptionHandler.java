package org.dromara.common.security.csrf;

import cn.hutool.http.HttpStatus;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.R;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * CSRF 来源校验异常处理。
 */
@Slf4j
@RestControllerAdvice
public class CsrfOriginExceptionHandler {

    @ExceptionHandler(CsrfOriginException.class)
    public R<Void> handle(CsrfOriginException exception, HttpServletRequest request) {
        log.warn("请求地址'{}'的 Cookie 会话来源校验失败: {}", request.getRequestURI(), exception.getMessage());
        return R.fail(HttpStatus.HTTP_FORBIDDEN, "请求来源校验失败，请刷新页面后重试");
    }
}
