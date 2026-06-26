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
        return payload;
    }

    private long resolveTokenTtlSeconds() {
        long ttl = kkFileViewProperties.getTokenTtlSeconds();
        return ttl > 0 ? ttl : 600L;
    }

}
