package org.dromara.common.security.event;

import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.utils.StringUtils;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;
import java.util.StringJoiner;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.LongSupplier;

/**
 * 统一安全事件日志与阈值告警。
 *
 * <p>所有安全相关异常（限流命中、验证码暴力尝试、密码重置拒绝、CSRF 来源拦截、登录锁定等）
 * 以单行结构化 WARN 日志输出，前缀固定为 {@code security_event}；
 * 同一事件类型在滑动时间窗内达到阈值后追加一条 ERROR 级 {@code security_alert}，
 * 供日志平台（ELK/Loki/SLS 等）基于关键字直接配置告警规则，实现"告警接入"的最小闭环。</p>
 *
 * <p>敏感值（手机号、邮箱、用户名等）一律由调用方哈希后传入；本组件会对所有值做空白字符清洗，
 * 防止换行伪造日志。</p>
 */
@Slf4j
@Component
public class SecurityEventLogger {

    private final ConcurrentMap<String, SlidingWindowCounter> alertCounters = new ConcurrentHashMap<>();
    private final LongSupplier clock;

    public SecurityEventLogger() {
        this(System::currentTimeMillis);
    }

    /**
     * 供测试注入可控时钟，避免依赖操作系统时间精度
     */
    SecurityEventLogger(LongSupplier clock) {
        this.clock = clock;
    }

    /**
     * 记录一条安全事件（WARN）。
     *
     * @param type       事件类型，如 verification_send_rate_limited
     * @param attributes 结构化属性，key 必须为字母数字/下划线/短横线
     */
    public void event(String type, Map<String, ?> attributes) {
        log.warn("security_event type={} {}", type, format(attributes));
    }

    /**
     * 记录安全事件，并在同类型事件于滑动窗口内达到阈值时输出一次 ERROR 级 security_alert。
     * 告警每窗口最多触发一次，窗口过期后重新计数。
     *
     * @param type       事件类型
     * @param threshold  触发告警的次数阈值（&gt; 0）
     * @param window     滑动窗口时长
     * @param attributes 结构化属性
     */
    public void alertOnThreshold(String type, int threshold, Duration window, Map<String, ?> attributes) {
        event(type, attributes);
        SlidingWindowCounter counter = alertCounters.computeIfAbsent(type, key -> new SlidingWindowCounter(clock));
        int count = counter.incrementAndGet(window);
        if (count == threshold) {
            log.error("security_alert type={} count={} threshold={} windowSeconds={} {}",
                type, count, threshold, window.toSeconds(), format(attributes));
        }
    }

    private static String format(Map<String, ?> attributes) {
        if (attributes == null || attributes.isEmpty()) {
            return "-";
        }
        StringJoiner joiner = new StringJoiner(" ");
        attributes.forEach((key, value) -> joiner.add(sanitize(key) + '=' + sanitize(value)));
        return joiner.toString();
    }

    private static String sanitize(Object value) {
        if (value == null) {
            return "-";
        }
        String text = StringUtils.trimToEmpty(String.valueOf(value));
        // 折叠全部空白字符，保证单行日志完整性，防止日志注入
        text = text.replaceAll("\\s+", "_");
        return text.isEmpty() ? "-" : text;
    }

    private static final class SlidingWindowCounter {

        private final LongSupplier clock;
        private long windowStartMillis;
        private int count;

        SlidingWindowCounter(LongSupplier clock) {
            this.clock = clock;
            this.windowStartMillis = clock.getAsLong();
        }

        synchronized int incrementAndGet(Duration window) {
            long now = clock.getAsLong();
            if (now - windowStartMillis >= window.toMillis()) {
                windowStartMillis = now;
                count = 0;
            }
            return ++count;
        }
    }
}
