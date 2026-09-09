package org.dromara.rpm.web;

import org.dromara.common.core.domain.R;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.web.handler.ErrorHttpMapping;
import org.dromara.common.web.handler.GlobalExceptionHandler;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.ResponseStatus;

import jakarta.servlet.http.HttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * FIND-16 客户端契约：前端只读 body.code；JSON API 不通过 HTTP 状态表达业务失败。
 */
@Tag("dev")
class RpmErrorHttpMappingContractTest {

    @Test
    void mapping_shouldPreserveBusinessCodeAndValidation500() throws Exception {
        assertEquals(520813, ErrorHttpMapping.serviceExceptionBodyCode(520813));
        assertEquals(500, ErrorHttpMapping.serviceExceptionBodyCode(null));
        assertEquals(400, ErrorHttpMapping.badRequest());
        assertEquals(500, ErrorHttpMapping.serverError());

        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        MockHttpServletRequest request = new MockHttpServletRequest("PUT", "/rpm/project/submit/complete/1");
        R<Void> biz = handler.handleServiceException(new ServiceException("仅在研", 520813), request);
        assertEquals(520813, biz.getCode());

        BeanPropertyBindingResult binding = new BeanPropertyBindingResult(new Object(), "bo");
        binding.addError(new FieldError("bo", "projectName", "不能为空"));
        R<Void> validation = handler.handleBindException(new BindException(binding));
        assertEquals(500, validation.getCode());

        assertNull(GlobalExceptionHandler.class
            .getMethod("handleServiceException", ServiceException.class, HttpServletRequest.class)
            .getAnnotation(ResponseStatus.class));
    }
}
