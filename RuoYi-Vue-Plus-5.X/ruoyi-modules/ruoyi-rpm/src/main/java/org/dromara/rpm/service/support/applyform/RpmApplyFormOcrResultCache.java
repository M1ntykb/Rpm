package org.dromara.rpm.service.support.applyform;

import lombok.extern.slf4j.Slf4j;
import org.dromara.common.redis.utils.RedisUtils;
import org.dromara.rpm.config.RpmApplyFormOcrProperties;
import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * 申报表 OCR 结果缓存（Redis）。
 * <p>键：{@code ocr:parse:result:{ossId}:{fileMd5}:{tessdataVersion}}
 * <p>同一 ossId 的申报表若文件 MD5 不变且 tessdata 版本不变，则复用上次 OCR 结果，避免重复 7-10min 解析。
 * <p>tessdata 升级（语言包/引擎版本变更）后应递增 {@code rpm.apply-form.ocr-cache.tessdata-version}，
 * 或通过 admin 端点 / 手动 {@code redis-cli --scan --pattern 'ocr:parse:result:*' | xargs redis-cli del} 清空。
 */
@Slf4j
@Component
public class RpmApplyFormOcrResultCache {

    private static final String KEY_PREFIX = "ocr:parse:result:";

    private final RpmApplyFormOcrProperties applyFormOcrProperties;

    /**
     * tessdata 版本号（配置项硬编码，运维侧升级 tessdata 后递增）。
     * 默认 {@code v1}；建议在 tessdata 语言包替换或 Tesseract 升级后改为 v2/v3...使旧缓存自动失效。
     */
    @Value("${rpm.apply-form.ocr-cache.tessdata-version:v1}")
    private String tessdataVersion;

    /**
     * 缓存 TTL（天），默认 7 天；超长任务结果不建议永驻，7d 覆盖典型重复解析窗口。
     */
    @Value("${rpm.apply-form.ocr-cache.ttl-days:7}")
    private int ttlDays;

    public RpmApplyFormOcrResultCache(RpmApplyFormOcrProperties applyFormOcrProperties) {
        this.applyFormOcrProperties = applyFormOcrProperties;
    }

    /**
     * 构建缓存键。
     */
    public String buildKey(Long ossId, String fileMd5) {
        return KEY_PREFIX + ossId + ":" + fileMd5 + ":" + tessdataVersion;
    }

    /**
     * 查询缓存。
     *
     * @return 命中则返回缓存的解析 VO，未命中或反序列化失败返回 null
     */
    public RpmApplyFormParseVo get(Long ossId, String fileMd5) {
        if (!applyFormOcrProperties.isAsyncEnabled()) {
            // 灰度关闭时不读缓存（同步入口仍可独立启用缓存，当前实现跟随 async-enabled）
            return null;
        }
        try {
            return RedisUtils.getCacheObject(buildKey(ossId, fileMd5));
        } catch (Exception ex) {
            log.warn("ocr result cache get failed ossId={} md5={} msg={}", ossId, fileMd5, ex.getMessage());
            return null;
        }
    }

    /**
     * 写入缓存（异步解析成功后调用）。
     */
    public void put(Long ossId, String fileMd5, RpmApplyFormParseVo vo) {
        if (!applyFormOcrProperties.isAsyncEnabled() || vo == null) {
            return;
        }
        try {
            RedisUtils.setCacheObject(buildKey(ossId, fileMd5), vo, Duration.ofDays(ttlDays));
            log.info("ocr result cache put ossId={} md5={} ttlDays={}", ossId, fileMd5, ttlDays);
        } catch (Exception ex) {
            // 缓存写入失败不影响主流程，仅记录
            log.warn("ocr result cache put failed ossId={} md5={} msg={}", ossId, fileMd5, ex.getMessage());
        }
    }

    public String getTessdataVersion() {
        return tessdataVersion;
    }
}
