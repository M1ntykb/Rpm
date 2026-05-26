package org.dromara.rpm.service.support.applyform;

import java.io.IOException;

/**
 * 扫描 PDF OCR 文本提取（M2.5 扩展点；默认 Stub 未启用，后续可接 Tesseract / 合规云 OCR）。
 */
public interface RpmApplyFormOcrTextExtractor {

    /** 当前运行环境是否具备 OCR 能力 */
    boolean isAvailable();

    /** 从 PDF 字节提取文本；不可用或失败时返回 null/空串 */
    String extractFromPdf(byte[] pdfBytes) throws IOException;

    /**
     * 成员表区域裁剪 OCR（首页下部高 DPI）；默认空实现。
     */
    default String extractMemberRegionFromPdf(byte[] pdfBytes) throws IOException {
        return "";
    }
}
