package org.dromara.common.oss.core;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.utils.StringUtils;

import java.io.Serial;
import java.io.Serializable;
import java.util.Map;

/**
 * OSS 故障转移备端配置。
 *
 * <p>写在 {@code sys_oss_config.ext1}，JSON 形如：
 * <pre>{@code {"failover":{"endpoint":"172.16.17.102:9994","accessKey":"minio","secretKey":"***","bucketName":"cxzx-project-manage","isHttps":"N"}}}</pre>
 *
 * <p>语义：主端（endpoint）连接级失败时自动切到备端；读操作在主端 404 时也会回源备端，
 * 兼容「本机 MinIO 未启动则走远端」的开发场景。未配置时行为与原逻辑完全一致。
 */
@Slf4j
@Data
public class OssFailoverConfig implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 备端访问站点（不带协议头） */
    private String endpoint;

    /** 备端 accessKey */
    private String accessKey;

    /** 备端 secretKey */
    private String secretKey;

    /** 备端桶名（为空时与主端一致） */
    private String bucketName;

    /** 备端自定义域名（可空） */
    private String domain;

    /** 备端是否 https（Y/N，默认 N） */
    private String isHttps;

    /** 备端区域（可空，默认 us-east-1） */
    private String region;

    /** 独立 ObjectMapper：该类会在无 Spring 上下文的场景（单测、早期装配）被调用 */
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /**
     * 从 ext1 JSON 解析备端配置。
     *
     * @param ext1 sys_oss_config.ext1
     * @return 无配置或不合法时返回 null（不启用故障转移）
     */
    public static OssFailoverConfig parse(String ext1) {
        if (StringUtils.isBlank(ext1)) {
            return null;
        }
        try {
            Map<String, Object> root = MAPPER.readValue(ext1, Map.class);
            if (root == null) {
                return null;
            }
            Object node = root.get("failover");
            if (!(node instanceof Map)) {
                return null;
            }
            OssFailoverConfig cfg = MAPPER.convertValue(node, OssFailoverConfig.class);
            if (cfg == null || StringUtils.isAnyBlank(cfg.getEndpoint(), cfg.getAccessKey(), cfg.getSecretKey())) {
                log.warn("[oss-failover] ext1 存在 failover 但 endpoint/accessKey/secretKey 不完整，忽略");
                return null;
            }
            return cfg;
        } catch (Exception e) {
            log.warn("[oss-failover] ext1 解析失败，忽略故障转移配置: {}", e.getMessage());
            return null;
        }
    }
}
