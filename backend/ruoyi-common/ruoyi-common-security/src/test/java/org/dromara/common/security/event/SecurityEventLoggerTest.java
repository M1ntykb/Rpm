package org.dromara.common.security.event;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@Tag("dev")
class SecurityEventLoggerTest {

    private SecurityEventLogger securityEventLogger;
    private ListAppender<ILoggingEvent> appender;

    @BeforeEach
    void setUp() {
        securityEventLogger = new SecurityEventLogger();
        Logger logger = (Logger) LoggerFactory.getLogger(SecurityEventLogger.class);
        appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
    }

    @AfterEach
    void tearDown() {
        ((Logger) LoggerFactory.getLogger(SecurityEventLogger.class)).detachAppender(appender);
    }

    @Test
    void eventShouldEmitStructuredWarnLog() {
        Map<String, Object> attributes = new LinkedHashMap<>();
        attributes.put("tenantId", "000000");
        attributes.put("targetHash", "abc123");

        securityEventLogger.event("verification_send_rate_limited", attributes);

        assertEquals(1, appender.list.size());
        ILoggingEvent event = appender.list.get(0);
        assertEquals(Level.WARN, event.getLevel());
        String message = event.getFormattedMessage();
        assertTrue(message.startsWith("security_event type=verification_send_rate_limited"));
        assertTrue(message.contains("tenantId=000000"));
        assertTrue(message.contains("targetHash=abc123"));
    }

    @Test
    void eventShouldSanitizeWhitespaceToPreventLogInjection() {
        securityEventLogger.event("csrf_origin_rejected", Map.of("source", "https://evil.example\nforge INFO ok"));

        String message = appender.list.get(0).getFormattedMessage();
        assertFalse(message.contains("\n"));
        assertTrue(message.contains("source=https://evil.example_forge_INFO_ok"));
    }

    @Test
    void alertShouldFireExactlyOnceWhenThresholdReached() {
        Map<String, String> attributes = Map.of("tenantId", "000000");

        for (int i = 0; i < 5; i++) {
            securityEventLogger.alertOnThreshold("password_reset_rejected", 3, Duration.ofMinutes(10), attributes);
        }

        long events = appender.list.stream()
            .filter(e -> e.getFormattedMessage().startsWith("security_event type=password_reset_rejected"))
            .count();
        long alerts = appender.list.stream()
            .filter(e -> e.getFormattedMessage().startsWith("security_alert type=password_reset_rejected"))
            .count();
        assertEquals(5, events);
        assertEquals(1, alerts);
        ILoggingEvent alert = appender.list.stream()
            .filter(e -> e.getFormattedMessage().startsWith("security_alert"))
            .findFirst().orElseThrow();
        assertEquals(Level.ERROR, alert.getLevel());
        assertTrue(alert.getFormattedMessage().contains("count=3"));
        assertTrue(alert.getFormattedMessage().contains("threshold=3"));
    }

    @Test
    void alertCounterShouldResetAfterWindowExpires() {
        // 注入可控时钟，避免依赖操作系统时间精度
        java.util.concurrent.atomic.AtomicLong time = new java.util.concurrent.atomic.AtomicLong(1_000_000);
        SecurityEventLogger clockedLogger = new SecurityEventLogger(time::get);
        Map<String, String> attributes = Map.of("k", "v");
        Duration window = Duration.ofMinutes(10);

        clockedLogger.alertOnThreshold("login_locked", 2, window, attributes);
        // 窗口过期后重新计数：单独一次不应触发告警
        time.addAndGet(window.toMillis() + 1);
        clockedLogger.alertOnThreshold("login_locked", 2, window, attributes);
        long alerts = appender.list.stream()
            .filter(e -> e.getFormattedMessage().startsWith("security_alert type=login_locked"))
            .count();
        assertEquals(0, alerts);

        // 新窗口内再次达到阈值 → 重新告警
        clockedLogger.alertOnThreshold("login_locked", 2, window, attributes);
        long alertsAfter = appender.list.stream()
            .filter(e -> e.getFormattedMessage().startsWith("security_alert type=login_locked"))
            .count();
        assertEquals(1, alertsAfter);
    }

    @Test
    void alertCountersShouldBeIsolatedByEventType() {
        securityEventLogger.alertOnThreshold("verification_consume_failed", 2, Duration.ofMinutes(10), Map.of());
        securityEventLogger.alertOnThreshold("csrf_origin_rejected", 2, Duration.ofMinutes(10), Map.of());
        securityEventLogger.alertOnThreshold("csrf_origin_rejected", 2, Duration.ofMinutes(10), Map.of());

        long alerts = appender.list.stream()
            .filter(e -> e.getFormattedMessage().startsWith("security_alert"))
            .count();
        // 仅 csrf_origin_rejected 达到阈值
        assertEquals(1, alerts);
        assertTrue(appender.list.stream()
            .anyMatch(e -> e.getFormattedMessage().startsWith("security_alert type=csrf_origin_rejected")));
    }
}
