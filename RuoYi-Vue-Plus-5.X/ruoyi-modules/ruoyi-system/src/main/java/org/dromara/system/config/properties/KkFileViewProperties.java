package org.dromara.system.config.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * kkFileView 在线预览配置（{@code kkfileview.*}）。
 */
@Data
@Component
@ConfigurationProperties(prefix = "kkfileview")
public class KkFileViewProperties {

    /**
     * 是否启用附件在线预览
     */
    private boolean enabled = true;

    /**
     * kkFileView 服务根地址，如 http://server.nceii.cn:9997。
     * <p>默认空，启用 kkFileView 预览前必须显式配置（避免开发/测试环境误连生产域名）。
     * {@link org.dromara.system.service.impl.SysOssServiceImpl#fillKkFileViewPreview} 会在 isBlank 时抛 ServiceException。
     */
    private String baseUrl = "";

    /**
     * 预览页动态水印（可为空）
     */
    private String watermarkTxt = "";

    /**
     * 是否启用 kkFileView 跨域代理（MinIO 内网地址时可能需要）
     */
    private boolean kkagent = false;

    /**
     * kkFileView 可访问的后端根地址，用于临时令牌流式下载（如 http://172.16.17.802:8080）。
     * 配置后优先于 MinIO 预签名 URL，Office 文档预览更稳定。
     */
    private String streamBaseUrl = "";

    /**
     * 传给 kkFileView 的 Office 预览模式：pdf / image / allImages
     */
    private String officePreviewType = "image";

    /**
     * 是否强制刷新 kkFileView 转换缓存
     */
    private boolean forceUpdatedCache = true;

    /**
     * 预览临时令牌有效期（秒）
     */
    private long tokenTtlSeconds = 600L;

}
