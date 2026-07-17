package org.dromara.system.service;

import org.dromara.system.domain.vo.SysOssVo;

/**
 * 可选的 OSS 可读性扩展校验（由业务模块实现，如 RPM 按项目路径鉴权）。
 * <p>返回 {@code true} 表示本检查器已放行；{@code false} 表示不适用，交由默认规则继续判定。</p>
 */
public interface ISysOssAccessChecker {

    /**
     * 尝试按业务规则放行对指定 OSS 对象的读（下载/预览/listByIds 元数据）。
     *
     * @param oss OSS 元数据
     * @return true 已放行；false 本检查器不适用
     */
    boolean tryAllow(SysOssVo oss);
}
