package org.dromara.system.service;

import cn.hutool.core.util.IdUtil;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.constant.GlobalConstants;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.redis.utils.RedisUtils;
import org.dromara.system.config.properties.KkFileViewProperties;
import org.dromara.system.domain.dto.OssPreviewTokenPayload;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * kkFileView 预览临时下载令牌
 */
@Service
@RequiredArgsConstructor
public class OssPreviewTokenService {

    private static final String TOKEN_KEY_PREFIX = GlobalConstants.GLOBAL_REDIS_KEY + "oss:preview:token:";

    private final KkFileViewProperties kkFileViewProperties;

    public String createToken(Long ossId, String tenantId) {
        String token = IdUtil.fastSimpleUUID();
        OssPreviewTokenPayload payload = new OssPreviewTokenPayload();
        payload.setOssId(ossId);
        payload.setTenantId(tenantId);
        RedisUtils.setCacheObject(TOKEN_KEY_PREFIX + token, payload, Duration.ofSeconds(resolveTokenTtlSeconds()));
        return token;
    }

    public OssPreviewTokenPayload consumeToken(String token, Long ossId) {
        if (StringUtils.isBlank(token)) {
            throw new ServiceException("预览令牌无效");
        }
        String key = TOKEN_KEY_PREFIX + token;
        OssPreviewTokenPayload payload = RedisUtils.getCacheObject(key);
        if (payload == null || payload.getOssId() == null || !payload.getOssId().equals(ossId)) {
            throw new ServiceException("预览令牌无效或已过期");
        }
        // 即焚：校验通过后立即删除，实现「一次性令牌」语义。
        // 决策依据：kkFileView 一次性下载源文件后本地渲染（非分页拉取），且有文件缓存，
        // 即焚不影响单次预览；用户重新点「预览」按钮会拿新 token，仅挡「用旧 URL 重复拉」。
        RedisUtils.deleteObject(key);
        return payload;
    }

    private long resolveTokenTtlSeconds() {
        long ttl = kkFileViewProperties.getTokenTtlSeconds();
        return ttl > 0 ? ttl : 600L;
    }

}
