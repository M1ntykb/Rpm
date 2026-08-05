package org.dromara.system.service.support;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("dev")
class NoticeContentSanitizerTest {

    private final NoticeContentSanitizer sanitizer = new NoticeContentSanitizer();

    @Test
    void sanitize_removesScriptsAndEventHandlers() {
        String sanitized = sanitizer.sanitize(
            "<p onclick='alert(1)'>正文</p><script>alert(1)</script><img src='https://example.com/a.png' onerror='alert(2)'>");

        assertTrue(sanitized.contains("<p>正文</p>"));
        assertTrue(sanitized.contains("https://example.com/a.png"));
        assertFalse(sanitized.toLowerCase().contains("script"));
        assertFalse(sanitized.toLowerCase().contains("onclick"));
        assertFalse(sanitized.toLowerCase().contains("onerror"));
    }

    @Test
    void sanitize_removesHttpLinksAndKeepsHttpsLinks() {
        String sanitized = sanitizer.sanitize(
            "<a href='http://unsafe.example/path'>http</a><a href='https://safe.example/path'>https</a>");

        assertFalse(sanitized.contains("http://unsafe.example/path"));
        assertTrue(sanitized.contains("https://safe.example/path"));
        assertTrue(sanitized.contains("nofollow"));
    }
}
