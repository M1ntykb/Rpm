package org.dromara.system.service;

import org.dromara.system.domain.vo.SysOssPreviewVo;
import org.dromara.system.domain.vo.SysOssVo;

/**
 * OSS 附件「内容识别预览」扩展点（由 RPM 等模块提供实现，解析文档为 HTML/文本）。
 */
public interface ISysOssContentPreviewProvider {

    /**
     * 尝试填充内容预览信息（通常仅纯文本）。
     *
     * @param oss    OSS 元数据
     * @param suffix 小写后缀（不含点）
     * @param bytes  文件字节
     * @param target 待填充预览 VO
     * @return 是否已由本实现处理
     */
    boolean tryFillPreview(SysOssVo oss, String suffix, byte[] bytes, SysOssPreviewVo target);

    /**
     * Office→HTML（当前产品仅旧版 .doc）。
     *
     * @return true 表示已填充 {@code content-html}
     */
    default boolean tryFillOfficeHtmlPreview(SysOssVo oss, String suffix, byte[] bytes, SysOssPreviewVo target) {
        return false;
    }

}
