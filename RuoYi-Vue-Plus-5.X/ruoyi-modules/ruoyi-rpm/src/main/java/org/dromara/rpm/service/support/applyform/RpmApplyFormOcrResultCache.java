package org.dromara.rpm.service.support.applyform;

import lombok.extern.slf4j.Slf4j;
import org.dromara.common.redis.utils.RedisUtils;
import org.dromara.rpm.config.RpmApplyFormOcrProperties;
import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * 申报表 OCR 结果缓存（Redis）。
 * <p>键：{@code ocr:parse:result:{ossId}:{fileMd5}:{engine}:{engineVersion}}
 */
@Slf4j
@Component
public class RpmApplyFormOcrResultCache {

    private static final String KEY_PREFIX = "ocr:parse:result:";

    private final RpmApplyFormOcrProperties applyFormOcrProperties;

    public RpmApplyFormOcrResultCache(RpmApplyFormOcrProperties applyFormOcrProperties) {
        this.applyFormOcrProperties = applyFormOcrProperties;
    }

    public boolean isCacheEnabled() {
        return applyFormOcrProperties.getOcrCache() != null && applyFormOcrProperties.getOcrCache().isEnabled();
    }

    public String resolveEngineVersion() {
        RpmApplyFormOcrProperties.OcrCache cache = applyFormOcrProperties.getOcrCache();
        if (cache == null || cache.getEngineVersion() == null) {
            return "v1";
        }
        return cache.getEngineVersion();
    }

    /**
     * 构建缓存键。
     */
    public String buildKey(Long ossId, String fileMd5, String engineId) {
        String engine = engineId == null ? RpmApplyFormOcrEngineIds.STUB : engineId;
        return KEY_PREFIX + ossId + ":" + fileMd5 + ":" + engine + ":" + resolveEngineVersion();
    }

    /**
     * 查询缓存。
     */
    public RpmApplyFormParseVo get(Long ossId, String fileMd5, String engineId) {
        if (!isCacheEnabled()) {
            return null;
        }
        try {
            return RedisUtils.getCacheObject(buildKey(ossId, fileMd5, engineId));
        } catch (Exception ex) {
            log.warn("ocr result cache get failed ossId={} md5={} msg={}", ossId, fileMd5, ex.getMessage());
            return null;
        }
    }

    /**
     * 写入缓存。
     */
    public void put(Long ossId, String fileMd5, String engineId, RpmApplyFormParseVo vo) {
        if (!isCacheEnabled() || vo == null) {
            return;
        }
        int ttlDays = applyFormOcrProperties.getOcrCache().getTtlDays() > 0
            ? applyFormOcrProperties.getOcrCache().getTtlDays() : 7;
        try {
            RedisUtils.setCacheObject(buildKey(ossId, fileMd5, engineId), vo, Duration.ofDays(ttlDays));
            log.info("ocr result cache put ossId={} md5={} engine={} ttlDays={}", ossId, fileMd5, engineId, ttlDays);
        } catch (Exception ex) {
            log.warn("ocr result cache put failed ossId={} md5={} msg={}", ossId, fileMd5, ex.getMessage());
        }
    }
}
