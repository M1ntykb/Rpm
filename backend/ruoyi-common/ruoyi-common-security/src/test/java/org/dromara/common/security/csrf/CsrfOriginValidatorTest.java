package org.dromara.common.security.csrf;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@Tag("dev")
class CsrfOriginValidatorTest {

    @Test
    void shouldNormalizeSchemeHostAndDefaultPort() {
        assertEquals("https://app.example.com", CsrfOriginValidator.normalizeOrigin("HTTPS://APP.EXAMPLE.COM:443/path?q=1"));
        assertEquals("http://app.example.com", CsrfOriginValidator.normalizeOrigin("http://app.example.com:80"));
        assertEquals("https://app.example.com:8443", CsrfOriginValidator.normalizeOrigin("https://app.example.com:8443/path"));
    }

    @Test
    void shouldRejectMalformedOrNonHttpOrigins() {
        assertNull(CsrfOriginValidator.normalizeOrigin(null));
        assertNull(CsrfOriginValidator.normalizeOrigin("null"));
        assertNull(CsrfOriginValidator.normalizeOrigin("javascript:alert(1)"));
        assertNull(CsrfOriginValidator.normalizeOrigin("https://user@app.example.com"));
        assertNull(CsrfOriginValidator.normalizeOrigin("//app.example.com"));
    }

    @Test
    void shouldAllowOnlyExactSameOriginOrConfiguredOrigin() {
        assertTrue(CsrfOriginValidator.isAllowed(
            "https://app.example.com/page", "https://app.example.com", null));
        assertTrue(CsrfOriginValidator.isAllowed(
            "https://trusted.example", "https://app.example.com", new String[]{"https://trusted.example"}));
        assertFalse(CsrfOriginValidator.isAllowed(
            "https://evil-app.example.com", "https://app.example.com", null));
        assertFalse(CsrfOriginValidator.isAllowed(
            "https://sub.trusted.example", "https://app.example.com", new String[]{"https://trusted.example"}));
        assertFalse(CsrfOriginValidator.isAllowed(
            "https://evil.example", "https://app.example.com", new String[]{"*"}));
    }

    @Test
    void shouldClassifyOnlyReadOnlyMethodsAsSafe() {
        assertTrue(CsrfOriginValidator.isSafeMethod("GET"));
        assertTrue(CsrfOriginValidator.isSafeMethod("HEAD"));
        assertTrue(CsrfOriginValidator.isSafeMethod("OPTIONS"));
        assertFalse(CsrfOriginValidator.isSafeMethod("POST"));
        assertFalse(CsrfOriginValidator.isSafeMethod("PUT"));
        assertFalse(CsrfOriginValidator.isSafeMethod("PATCH"));
        assertFalse(CsrfOriginValidator.isSafeMethod("DELETE"));
    }
}
