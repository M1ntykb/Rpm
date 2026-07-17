package org.dromara.system.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * OSS 附件在线预览信息
 */
@Data
public class SysOssPreviewVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 预览模式：native-pdf | native-image | content-html | content-text | docx-preview | office-pdf
     */
    private String previewMode;

    /**
     * 预览地址（历史兼容字段；docx-preview 不使用）
     */
    private String previewUrl;

    /**
     * 浏览器原生预览地址（PDF/图片预签名或网关代理 URL）
     */
    private String nativeUrl;

    /**
     * HTML 正文（旧版 .doc 等）
     */
    private String contentHtml;

    /**
     * 纯文本正文（txt / csv / md）
     */
    private String contentText;

    /**
     * 是否使用了 OCR 识别
     */
    private Boolean ocrUsed;

    /**
     * 预览说明
     */
    private String previewHint;

    /**
     * 文件原名
     */
    private String originalName;

    /**
     * 文件后缀（含点，如 .pdf）
     */
    private String fileSuffix;

}
