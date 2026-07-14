package org.dromara.system.service;

import org.dromara.system.domain.vo.SysOssPreviewVo;
import org.dromara.system.domain.vo.SysOssVo;

/**
 * OSS 附件「内容识别预览」扩展点（由 RPM 等模块提供实现，解析文档为 HTML/文本，避免 kkFileView 转图片）。
 */
public interface ISysOssContentPreviewProvider {

    /**
     * 尝试填充内容预览信息（优先于 kkFileView，通常仅纯文本）。
     *
     * @param oss    OSS 元数据
     * @param suffix 小写后缀（不含点）
     * @param bytes  文件字节
     * @param target 待填充预览 VO
     * @return 是否已由本实现处理（true 则不再走 kkFileView）
     */
    boolean tryFillPreview(SysOssVo oss, String suffix, byte[] bytes, SysOssPreviewVo target);

    /**
     * kkFileView 未启用、未配置或调用失败时的 Office→HTML 回退。
     * <p>默认不支持；RPM 模块可覆盖以渲染 doc/docx/xls/xlsx。
     *
     * @return true 表示已填充 {@code content-html}
     */
    default boolean tryFillOfficeHtmlPreview(SysOssVo oss, String suffix, byte[] bytes, SysOssPreviewVo target) {
        return false;
    }

}
