package org.dromara.common.web.config;

import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.filter.CorsFilter;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("dev")
class CorsOriginPolicyTest {

    @Test
    void emptyConfigYieldsNoOrigins() {
        assertTrue(CorsOriginPolicy.parseExactOrigins(null).isEmpty());
        assertTrue(CorsOriginPolicy.parseExactOrigins("").isEmpty());
        assertTrue(CorsOriginPolicy.parseExactOrigins("  ,  ").isEmpty());
    }

    @Test
    void parsesExactHttpOrigins() {
        List<String> origins = CorsOriginPolicy.parseExactOrigins(
            "https://app.example.com, http://localhost:80 ");
        assertEquals(List.of("https://app.example.com", "http://localhost:80"), origins);
    }

    @Test
    void rejectsWildcardAndNonHttpOrigins() {
        assertThrows(IllegalStateException.class, () -> CorsOriginPolicy.parseExactOrigins("*"));
        assertThrows(IllegalStateException.class,
            () -> CorsOriginPolicy.parseExactOrigins("https://*.example.com"));
        assertThrows(IllegalStateException.class,
            () -> CorsOriginPolicy.parseExactOrigins("javascript:alert(1)"));
    }

    @Test
    void corsFilterEchoesOnlyAllowlistedOrigin() throws ServletException, IOException {
        CorsFilter filter = corsFilter("https://app.example.com");

        MockHttpServletResponse allowed = dispatch(filter, "https://app.example.com");
        assertEquals("https://app.example.com", allowed.getHeader("Access-Control-Allow-Origin"));
        assertEquals("true", allowed.getHeader("Access-Control-Allow-Credentials"));

        MockHttpServletResponse denied = dispatch(filter, "https://evil.example");
        assertNull(denied.getHeader("Access-Control-Allow-Origin"));
    }

    @Test
    void corsFilterWithEmptyAllowlistDeniesCrossOrigin() throws ServletException, IOException {
        CorsFilter filter = corsFilter("");
        MockHttpServletResponse response = dispatch(filter, "https://app.example.com");
        assertNull(response.getHeader("Access-Control-Allow-Origin"));
        assertEquals(403, response.getStatus());
    }

    @Test
    void emptyAllowlistAllowsViteProxiedSameOriginLoginPost() throws ServletException, IOException {
        CorsFilter filter = corsFilter("");
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/auth/login");
        request.setScheme("http");
        request.setServerName("localhost");
        request.setServerPort(8080);
        request.addHeader("Origin", "http://127.0.0.1");
        request.addHeader("X-Forwarded-Host", "127.0.0.1");
        request.addHeader("X-Forwarded-Proto", "http");
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        assertEquals(200, response.getStatus());
        assertNull(response.getHeader("Access-Control-Allow-Origin"));
    }

    @Test
    void emptyAllowlistRejectsSpoofedCrossOriginLoginPost() throws ServletException, IOException {
        CorsFilter filter = corsFilter("");
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/auth/login");
        request.setScheme("http");
        request.setServerName("localhost");
        request.setServerPort(8080);
        request.addHeader("Origin", "https://evil.example");
        request.addHeader("Host", "localhost:8080");
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        assertEquals(403, response.getStatus());
    }

    private static CorsFilter corsFilter(String allowedOriginPatterns) {
        ResourcesConfig config = new ResourcesConfig();
        ReflectionTestUtils.setField(config, "allowedOriginPatterns", allowedOriginPatterns);
        return config.corsFilter();
    }

    private static MockHttpServletResponse dispatch(CorsFilter filter, String origin)
        throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/system/user/list");
        request.addHeader("Origin", origin);
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response;
    }
}
