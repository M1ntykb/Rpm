package org.dromara.rpm.service.support.applyform;

import org.dromara.common.core.utils.StringUtils;

/**
 * 判断 PDFBox 提取结果是否像扫描件（几乎无可用文本层）。
 */
final class RpmApplyFormPdfScanDetector {

    private static final int MIN_MEANINGFUL_CHARS = 80;

    private RpmApplyFormPdfScanDetector() {
    }

    static boolean isLikelyScanned(String extractedText) {
        if (StringUtils.isBlank(extractedText)) {
            return true;
        }
        String compact = extractedText.replaceAll("\\s+", "");
        if (compact.length() < MIN_MEANINGFUL_CHARS) {
            return true;
        }
        return !hasTemplateKeyword(compact);
    }

    private static boolean hasTemplateKeyword(String text) {
        return text.contains("填报单位") || text.contains("项目名称") || text.contains("项目组")
            || text.contains("科研项目") || text.contains("研究目标");
    }
}
