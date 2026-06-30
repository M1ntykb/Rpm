package org.dromara.rpm.service.support.applyform;

import org.dromara.rpm.config.RpmApplyFormOcrProperties;
import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * OCR 结果缓存单测：缓存键格式、灰度关闭时不读写 Redis、tessdataVersion 注入。
 * <p>不依赖真实 Redis（RedisUtils 静态调用通过灰度开关 gate 规避；buildKey 为纯逻辑）。
 */
@Tag("dev")
class RpmApplyFormOcrResultCacheTest {

    private RpmApplyFormOcrProperties properties;
    private RpmApplyFormOcrResultCache cache;

    @BeforeEach
    void setUp() {
        properties = mock(RpmApplyFormOcrProperties.class);
        cache = new RpmApplyFormOcrResultCache(properties);
        ReflectionTestUtils.setField(cache, "tessdataVersion", "v1");
        ReflectionTestUtils.setField(cache, "ttlDays", 7);
    }

    @Test
    void buildKey_shouldContainOssIdMd5AndVersion() {
        String key = cache.buildKey(123L, "abc123def456");
        assertEquals("ocr:parse:result:123:abc123def456:v1", key);
    }

    @Test
    void get_whenAsyncDisabled_shouldReturnNullWithoutRedis() {
        when(properties.isAsyncEnabled()).thenReturn(false);
        // 不 mock RedisUtils：若误调用会因无 Spring 上下文抛异常，从而 fail；返回 null 即未调用
        RpmApplyFormParseVo vo = cache.get(123L, "md5");
        assertNull(vo);
    }

    @Test
    void put_whenAsyncDisabled_shouldBeNoop() {
        when(properties.isAsyncEnabled()).thenReturn(false);
        RpmApplyFormParseVo vo = new RpmApplyFormParseVo();
        // 调用 put，验证 gate 早返回；不抛异常即说明未触达 RedisUtils
        cache.put(123L, "md5", vo);
    }

    @Test
    void put_whenVoNull_shouldBeNoopEvenIfEnabled() {
        when(properties.isAsyncEnabled()).thenReturn(true);
        cache.put(123L, "md5", null);
        // 不抛异常即说明 null 早返回
    }
}
