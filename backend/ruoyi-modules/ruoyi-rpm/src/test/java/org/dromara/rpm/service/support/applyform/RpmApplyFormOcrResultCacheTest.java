package org.dromara.rpm.service.support.applyform;

import org.dromara.rpm.config.RpmApplyFormOcrProperties;
import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

@Tag("dev")
class RpmApplyFormOcrResultCacheTest {

    private RpmApplyFormOcrProperties properties;
    private RpmApplyFormOcrResultCache cache;

    @BeforeEach
    void setUp() {
        properties = new RpmApplyFormOcrProperties();
        RpmApplyFormOcrProperties.OcrCache ocrCache = new RpmApplyFormOcrProperties.OcrCache();
        ocrCache.setEnabled(true);
        ocrCache.setEngineVersion("v1");
        properties.setOcrCache(ocrCache);
        cache = new RpmApplyFormOcrResultCache(properties);
    }

    @Test
    void buildKey_shouldContainOssIdMd5EngineAndVersion() {
        String key = cache.buildKey(123L, "abc123def456", RpmApplyFormOcrEngineIds.TESSERACT);
        assertEquals("ocr:parse:result:123:abc123def456:tesseract:v1", key);
    }

    @Test
    void get_whenCacheDisabled_shouldReturnNullWithoutRedis() {
        properties.getOcrCache().setEnabled(false);
        RpmApplyFormParseVo vo = cache.get(123L, "md5", RpmApplyFormOcrEngineIds.TESSERACT);
        assertNull(vo);
    }

    @Test
    void put_whenCacheDisabled_shouldBeNoop() {
        properties.getOcrCache().setEnabled(false);
        cache.put(123L, "md5", RpmApplyFormOcrEngineIds.TESSERACT, new RpmApplyFormParseVo());
    }

    @Test
    void put_whenVoNull_shouldBeNoopEvenIfEnabled() {
        cache.put(123L, "md5", RpmApplyFormOcrEngineIds.TESSERACT, null);
    }
}
