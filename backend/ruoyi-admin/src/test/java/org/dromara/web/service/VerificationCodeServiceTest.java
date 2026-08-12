package org.dromara.web.service;

import cn.hutool.extra.spring.SpringUtil;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.ServletUtils;
import org.dromara.common.redis.utils.RedisUtils;
import org.dromara.common.security.event.SecurityEventLogger;
import org.dromara.common.tenant.helper.TenantHelper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.MockitoAnnotations;
import org.redisson.api.RBucket;
import org.redisson.api.RateType;
import org.redisson.api.RedissonClient;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 验证码安全回归测试（BE-04/BE-07 验收 + 12.1 认证用例）。
 * 覆盖一次性消费、重放拒绝、并发消费唯一成功、多维绑定键与多维限流。
 */
@Tag("dev")
class VerificationCodeServiceTest {

    private static final String TENANT = "000001";
    private static final String CLIENT = "e5cd7e4891bf95d1d19206ce24a7b32e";
    private static final String TARGET = "13800000000";

    // RedisUtils.CLIENT 仅在类首次加载时赋值一次，必须共享同一个 mock，避免后续测试拿到上个用例的孤立 mock
    private static final RedissonClient SHARED_REDISSON = mock(RedissonClient.class);

    @Mock
    private SecurityEventLogger securityEventLogger;

    private VerificationCodeService service;

    private AutoCloseable mocks;
    private MockedStatic<SpringUtil> springUtil;
    private MockedStatic<RedisUtils> redisUtils;
    private MockedStatic<TenantHelper> tenantHelper;
    private MockedStatic<ServletUtils> servletUtils;

    @BeforeEach
    void setUp() {
        mocks = MockitoAnnotations.openMocks(this);
        service = new VerificationCodeService(securityEventLogger);
        // RedisUtils 静态初始化调用 SpringUtils.getBean（实际声明在 hutool SpringUtil），
        // 必须先 mock SpringUtil 并让 getBean 返回可用的 RedissonClient，RedisUtils 才能安全加载；
        // 这样并发线程（静态 mock 仅对注册线程生效）也能走真实 CAS 链路。
        reset(SHARED_REDISSON);
        springUtil = mockStatic(SpringUtil.class);
        springUtil.when(() -> SpringUtil.getBean(RedissonClient.class)).thenReturn(SHARED_REDISSON);
        redisUtils = mockStatic(RedisUtils.class);
        tenantHelper = mockStatic(TenantHelper.class);
        servletUtils = mockStatic(ServletUtils.class);
        // 动态租户直接在当前上下文执行
        tenantHelper.when(() -> TenantHelper.dynamic(anyString(), ArgumentMatchers.<Supplier<Object>>any()))
            .thenAnswer(inv -> inv.getArgument(1, Supplier.class).get());
    }

    @AfterEach
    void tearDown() throws Exception {
        redisUtils.close();
        tenantHelper.close();
        servletUtils.close();
        springUtil.close();
        mocks.close();
    }

    @Test
    void blankCodeShouldFailWithoutTouchingRedis() {
        assertFalse(service.consume(TENANT, CLIENT, "login", "sms", TARGET, ""));
        assertFalse(service.consume(TENANT, CLIENT, "login", "sms", TARGET, null));
        redisUtils.verifyNoInteractions();
    }

    @Test
    void replayShouldFailAfterFirstSuccessfulConsume() {
        // Redis CAS 语义：第一次消费成功，同键第二次必然失败
        redisUtils.when(() -> RedisUtils.compareAndDeleteCacheObject(anyString(), anyString()))
            .thenReturn(true, false);

        assertTrue(service.consume(TENANT, CLIENT, "reset-password", "sms", TARGET, "123456"));
        assertFalse(service.consume(TENANT, CLIENT, "reset-password", "sms", TARGET, "123456"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void concurrentConsumeShouldAllowExactlyOneSuccess() throws Exception {
        // MockedStatic 仅对注册线程（主线程）生效，并发线程执行真实 compareAndDeleteCacheObject，
        // 因此用 mock RedissonClient + RBucket 模拟 Redis 原子 CAS：仅一个线程能消费成功。
        AtomicBoolean consumed = new AtomicBoolean(false);
        RBucket<String> bucket = mock(RBucket.class);
        when(SHARED_REDISSON.getBucket(anyString())).thenReturn((RBucket) bucket);
        when(bucket.compareAndSet(anyString(), isNull()))
            .thenAnswer(inv -> consumed.compareAndSet(false, true));

        int threads = 8;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        try {
            List<Future<Boolean>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    ready.await();
                    return service.consume(TENANT, CLIENT, "login", "sms", TARGET, "654321");
                }));
            }
            int successes = 0;
            for (Future<Boolean> future : futures) {
                if (future.get()) {
                    successes++;
                }
            }
            assertEquals(1, successes, "并发消费同一验证码只能有一个请求成功");
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void consumeKeyShouldBindTenantClientPurposeChannelAndTarget() {
        List<String> keys = new ArrayList<>();
        redisUtils.when(() -> RedisUtils.compareAndDeleteCacheObject(anyString(), anyString()))
            .thenAnswer(inv -> {
                keys.add(inv.getArgument(0));
                return true;
            });

        service.consume(TENANT, CLIENT, "login", "sms", TARGET, "111111");
        String baseline = keys.get(0);
        assertNotNull(baseline);

        // 任一维度变化都必须生成不同的键，防止跨场景复用
        service.consume("000002", CLIENT, "login", "sms", TARGET, "111111");
        service.consume(TENANT, "other-client", "login", "sms", TARGET, "111111");
        service.consume(TENANT, CLIENT, "reset-password", "sms", TARGET, "111111");
        service.consume(TENANT, CLIENT, "login", "email", TARGET, "111111");
        service.consume(TENANT, CLIENT, "login", "sms", "13900000000", "111111");

        assertEquals(6, keys.size());
        for (int i = 1; i < keys.size(); i++) {
            assertNotEquals(baseline, keys.get(i), "第 " + i + " 个维度变化后键必须不同");
        }
        // 相同输入键确定一致
        keys.clear();
        service.consume(TENANT, CLIENT, "login", "sms", TARGET, "111111");
        assertEquals(baseline, keys.get(0));
    }

    @Test
    void consumeFailureShouldEmitSecurityEvent() {
        redisUtils.when(() -> RedisUtils.compareAndDeleteCacheObject(anyString(), anyString()))
            .thenReturn(false);

        assertFalse(service.consume(TENANT, CLIENT, "login", "sms", TARGET, "000000"));
        verify(securityEventLogger).alertOnThreshold(
            eq("verification_consume_failed"), anyInt(), any(Duration.class), anyMap());
    }

    @Test
    void normalizePurposeShouldRejectUnsupportedValue() {
        assertThrows(ServiceException.class, () -> service.normalizePurpose("delete-account"));
        assertEquals("login", service.normalizePurpose(null));
        assertEquals("login", service.normalizePurpose("LOGIN"));
        assertEquals("reset-password", service.normalizePurpose("reset-password"));
    }

    @Test
    void resolveClientIdShouldRejectBlank() {
        assertThrows(ServiceException.class, () -> service.resolveClientId(" "));
        assertEquals("abc", service.resolveClientId(" abc "));
    }

    @Test
    void checkSendRateShouldPassUnderBudget() {
        servletUtils.when(ServletUtils::getClientIP).thenReturn("10.0.0.1");
        redisUtils.when(() -> RedisUtils.rateLimiter(anyString(), any(RateType.class), anyInt(), anyInt()))
            .thenReturn(5L);

        assertDoesNotThrow(() -> service.checkSendRate(TENANT, "login", "sms", TARGET));
        // 目标、IP、租户三个维度各检查一次
        redisUtils.verify(() -> RedisUtils.rateLimiter(contains("rate:target:"), any(RateType.class), eq(5), eq(3600)));
        redisUtils.verify(() -> RedisUtils.rateLimiter(contains("rate:ip:"), any(RateType.class), eq(10), eq(60)));
        redisUtils.verify(() -> RedisUtils.rateLimiter(contains("rate:tenant:"), any(RateType.class), eq(100), eq(60)));
    }

    @Test
    void checkSendRateShouldRejectWhenAnyDimensionExhausted() {
        servletUtils.when(ServletUtils::getClientIP).thenReturn("10.0.0.1");

        // 目标维度耗尽
        redisUtils.when(() -> RedisUtils.rateLimiter(anyString(), any(RateType.class), anyInt(), anyInt()))
            .thenReturn(-1L, 5L, 5L);
        assertThrows(ServiceException.class, () -> service.checkSendRate(TENANT, "login", "sms", TARGET));
        verify(securityEventLogger).alertOnThreshold(
            eq("verification_send_rate_limited"), anyInt(), any(Duration.class), anyMap());

        // 目标通过、IP 维度耗尽（攻击者轮换目标仍被拦截）
        redisUtils.when(() -> RedisUtils.rateLimiter(anyString(), any(RateType.class), anyInt(), anyInt()))
            .thenReturn(5L, -1L, 5L);
        assertThrows(ServiceException.class, () -> service.checkSendRate(TENANT, "login", "sms", TARGET));

        // 目标/IP 通过、租户维度耗尽
        redisUtils.when(() -> RedisUtils.rateLimiter(anyString(), any(RateType.class), anyInt(), anyInt()))
            .thenReturn(5L, 5L, -1L);
        assertThrows(ServiceException.class, () -> service.checkSendRate(TENANT, "login", "sms", TARGET));
    }
}
