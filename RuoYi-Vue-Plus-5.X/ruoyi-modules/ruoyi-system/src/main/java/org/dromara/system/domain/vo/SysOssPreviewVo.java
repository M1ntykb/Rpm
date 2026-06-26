package org.dromara.system.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * OSS 附件 kkFileView 预览信息
 */
@Data
public class SysOssPreviewVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 预览模式：native-pdf | native-image | content-html | content-text | kkfileview
     */
    private String previewMode;

    /**
     * kkFileView 预览地址（previewMode=kkfileview 时使用）
     */
    private String previewUrl;

    /**
     * 浏览器原生预览地址（PDF/图片预签名 URL）
     */
    private String nativeUrl;

    /**
     * HTML 正文（Word/Excel 结构化预览）
     */
    private String contentHtml;

    /**
     * 纯文本正文（txt / OCR 识别结果）
     */
    private String contentText;

    /**
     * 是否使用了 OCR 识别
     */
    private Boolean ocrUsed;

    /**
     * 预览说明（如 OCR 提示）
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
