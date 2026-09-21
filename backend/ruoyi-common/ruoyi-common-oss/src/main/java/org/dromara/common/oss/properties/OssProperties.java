package org.dromara.common.oss.properties;

import lombok.Data;

/**
 * OSS对象存储 配置属性
 *
 * @author Lion Li
 */
@Data
public class OssProperties {

    /**
     * 租户id
     */
    private String tenantId;

    /**
     * 访问站点
     */
    private String endpoint;

    /**
     * 自定义域名
     */
    private String domain;

    /**
     * 前缀
     */
    private String prefix;

    /**
     * ACCESS_KEY
     */
    private String accessKey;

    /**
     * SECRET_KEY
     */
    private String secretKey;

    /**
     * 存储空间名
     */
    private String bucketName;

    /**
     * 存储区域
     */
    private String region;

    /**
     * 是否https（Y=是,N=否）
     */
    private String isHttps;

    /**
     * 桶权限类型(0private 1public 2custom)
     */
    private String accessPolicy;

    /**
     * 上传写流等待超时（秒）
     * 为空时走全局配置或默认值
     */
    private Long uploadSubscribeTimeoutSeconds;

    /**
     * 扩展配置（JSON）。支持 {@code {"failover":{endpoint,accessKey,secretKey,bucketName,...}}}
     * 故障转移备端：主端连接失败时自动切备端，读操作主端 404 时回源备端。
     */
    private String ext1;

}
