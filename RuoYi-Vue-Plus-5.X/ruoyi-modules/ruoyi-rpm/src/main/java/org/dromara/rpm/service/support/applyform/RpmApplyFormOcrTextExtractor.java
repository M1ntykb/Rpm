package org.dromara.rpm.service.support.applyform;

import java.io.IOException;

/**
 * 扫描 PDF OCR 文本提取（M2.5 扩展点；默认 Stub 未启用，后续可接 Tesseract / Unlimited-OCR 侧车）。
 */
public interface RpmApplyFormOcrTextExtractor {

    /** 引擎标识，用于缓存键与 UI 提示（如 {@code tesseract}、{@code unlimited}）。 */
    String engineId();

    /** 当前运行环境是否具备 OCR 能力 */
    boolean isAvailable();

    /** 单次 multi-page 解析已覆盖成员表时，跳过 member-region 二次 OCR。 */
    default boolean supportsSinglePassMember() {
        return false;
    }

    /** 从 PDF 字节提取文本；不可用或失败时返回 null/空串 */
    default String extractFromPdf(byte[] pdfBytes) throws IOException {
        return extractFromPdf(pdfBytes, OcrExtractOptions.empty());
    }

    /** 带进度与页数选项的全文 OCR。 */
    String extractFromPdf(byte[] pdfBytes, OcrExtractOptions opts) throws IOException;

    /**
     * 成员表区域裁剪 OCR（首页下部高 DPI）；默认空实现。
     */
    default String extractMemberRegionFromPdf(byte[] pdfBytes) throws IOException {
        return extractMemberRegionFromPdf(pdfBytes, OcrExtractOptions.empty());
    }

    default String extractMemberRegionFromPdf(byte[] pdfBytes, OcrExtractOptions opts) throws IOException {
        return "";
    }

    /** 供 UI 展示的引擎友好名称。 */
    default String engineDisplayName() {
        return engineId();
    }
}
