package org.dromara.common.web.handler;

import org.dromara.common.core.domain.R;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.exception.SseException;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.NoHandlerFoundException;

import java.io.IOException;
import java.lang.reflect.Method;

import jakarta.servlet.http.HttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * FIND-16：JSON API 保持 HTTP 200（handler 无 {@code @ResponseStatus}），语义在 body.code。
 */
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/rpm/project/list");

    @Test
    void serviceExceptionWithBusinessCode_shouldKeepCodeInBody() {
        R<Void> result = handler.handleServiceException(new ServiceException("仅在研状态项目允许申请完结", 520813), request);
        assertEquals(520813, result.getCode());
        assertEquals("仅在研状态项目允许申请完结", result.getMsg());
    }

    @Test
    void serviceExceptionWithoutCode_shouldUse500() {
        R<Void> result = handler.handleServiceException(new ServiceException("项目不存在"), request);
        assertEquals(ErrorHttpMapping.serverError(), result.getCode());
        assertEquals("项目不存在", result.getMsg());
    }

    @Test
    void bindException_shouldKeepHistorical500Not400() {
        BeanPropertyBindingResult binding = new BeanPropertyBindingResult(new Object(), "bo");
        binding.addError(new FieldError("bo", "projectName", "不能为空"));
        R<Void> result = handler.handleBindException(new BindException(binding));
        assertEquals(ErrorHttpMapping.serverError(), result.getCode());
    }

    @Test
    void jsonApiHandlers_shouldNotSetHttpStatusExceptSseAndIo() throws Exception {
        Method service = GlobalExceptionHandler.class.getMethod(
            "handleServiceException", ServiceException.class, HttpServletRequest.class);
        assertNull(service.getAnnotation(ResponseStatus.class));

        Method bind = GlobalExceptionHandler.class.getMethod("handleBindException", BindException.class);
        assertNull(bind.getAnnotation(ResponseStatus.class));

        Method runtime = GlobalExceptionHandler.class.getMethod(
            "handleRuntimeException", RuntimeException.class, HttpServletRequest.class);
        assertNull(runtime.getAnnotation(ResponseStatus.class));

        Method sse = GlobalExceptionHandler.class.getMethod(
            "handleNotLoginException", SseException.class, HttpServletRequest.class);
        assertEquals(org.springframework.http.HttpStatus.UNAUTHORIZED, sse.getAnnotation(ResponseStatus.class).value());

        Method io = GlobalExceptionHandler.class.getMethod(
            "handleIoException", IOException.class, HttpServletRequest.class);
        assertEquals(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR, io.getAnnotation(ResponseStatus.class).value());
    }

    @Test
    void methodNotAllowed_shouldUse405BodyCode() {
        R<Void> result = handler.handleHttpRequestMethodNotSupported(
            new HttpRequestMethodNotSupportedException("PATCH"), request);
        assertEquals(ErrorHttpMapping.methodNotAllowed(), result.getCode());
    }

    @Test
    void notFound_shouldUse404BodyCode() {
        R<Void> result = handler.handleNoHandlerFoundException(
            new NoHandlerFoundException("GET", "/missing", new org.springframework.http.HttpHeaders()), request);
        assertEquals(ErrorHttpMapping.notFound(), result.getCode());
    }

    @Test
    void unreadableBody_shouldUse400BodyCode() {
        R<Void> result = handler.handleHttpMessageNotReadableException(
            new HttpMessageNotReadableException("bad json", (org.springframework.http.HttpInputMessage) null), request);
        assertEquals(ErrorHttpMapping.badRequest(), result.getCode());
    }

    @Test
    void unknownRuntime_shouldHideInternalDetail() {
        R<Void> result = handler.handleRuntimeException(new RuntimeException("SQLSyntaxErrorException: rpm_x"), request);
        assertEquals(ErrorHttpMapping.serverError(), result.getCode());
        assertEquals("系统繁忙，请稍后重试", result.getMsg());
    }
}
