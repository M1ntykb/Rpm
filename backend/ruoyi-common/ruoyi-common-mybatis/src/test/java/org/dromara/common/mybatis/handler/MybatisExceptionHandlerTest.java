package org.dromara.common.mybatis.handler;

import cn.dev33.satoken.exception.NotLoginException;
import cn.hutool.http.HttpStatus;
import com.baomidou.dynamic.datasource.exception.CannotFindDataSourceException;
import jakarta.servlet.http.HttpServletRequest;
import org.dromara.common.core.domain.R;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.MyBatisSystemException;
import org.springframework.dao.DuplicateKeyException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@Tag("dev")
class MybatisExceptionHandlerTest {

    private final MybatisExceptionHandler handler = new MybatisExceptionHandler();

    @Test
    void unknownMybatisException_shouldNotEchoSqlOrTable() {
        HttpServletRequest request = request("/rpm/project/list");
        MyBatisSystemException ex = new MyBatisSystemException(
            new RuntimeException("### Error querying database. Cause: java.sql.SQLException: Table 'rpm_secret.t_budget' doesn't exist ### SQL: SELECT * FROM t_budget WHERE id = 1"));

        R<Void> result = handler.handleCannotFindDataSourceException(ex, request);

        assertEquals(HttpStatus.HTTP_INTERNAL_ERROR, result.getCode());
        assertEquals(DbAccessErrorMessages.ACCESS_ERROR, result.getMsg());
        assertFalse(result.getMsg().contains("SELECT"));
        assertFalse(result.getMsg().contains("t_budget"));
        assertFalse(result.getMsg().contains("rpm_secret"));
        assertFalse(result.getMsg().contains("SQLException"));
    }

    @Test
    void unavailableCause_shouldUseUnavailableCopy() {
        HttpServletRequest request = request("/rpm/project/list");
        MyBatisSystemException ex = new MyBatisSystemException(
            new RuntimeException("Could not get JDBC Connection; Communications link failure"));

        R<Void> result = handler.handleCannotFindDataSourceException(ex, request);

        assertEquals(DbAccessErrorMessages.UNAVAILABLE, result.getMsg());
        assertFalse(result.getMsg().toLowerCase().contains("jdbc"));
    }

    @Test
    void missingDatasource_shouldKeepStableCopy() {
        HttpServletRequest request = request("/rpm/project/list");
        MyBatisSystemException ex = new MyBatisSystemException(
            new CannotFindDataSourceException("slave"));

        R<Void> result = handler.handleCannotFindDataSourceException(ex, request);

        assertEquals(DbAccessErrorMessages.DATASOURCE_NOT_FOUND, result.getMsg());
        assertFalse(result.getMsg().contains("slave"));
    }

    @Test
    void notLoginCause_shouldReturnUnauthorizedCopy() {
        HttpServletRequest request = request("/rpm/project/list");
        MyBatisSystemException ex = new MyBatisSystemException(
            new NotLoginException("token expired", "login", "token"));

        R<Void> result = handler.handleCannotFindDataSourceException(ex, request);

        assertEquals(HttpStatus.HTTP_UNAUTHORIZED, result.getCode());
        assertEquals("认证失败，无法访问系统资源", result.getMsg());
    }

    @Test
    void duplicateKey_shouldNotEchoConstraintDetail() {
        HttpServletRequest request = request("/rpm/project");
        DuplicateKeyException ex = new DuplicateKeyException(
            "Duplicate entry 'HKYGS2026-C1' for key 'uk_rpm_project_no'");

        R<Void> result = handler.handleDuplicateKeyException(ex, request);

        assertEquals(HttpStatus.HTTP_CONFLICT, result.getCode());
        assertEquals(DbAccessErrorMessages.DUPLICATE_KEY, result.getMsg());
        assertFalse(result.getMsg().contains("HKYGS2026-C1"));
        assertFalse(result.getMsg().contains("uk_rpm_project_no"));
    }

    private static HttpServletRequest request(String uri) {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getRequestURI()).thenReturn(uri);
        return request;
    }
}
