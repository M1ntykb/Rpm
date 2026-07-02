package org.dromara.rpm.service.support.applyform;

/**
 * 同线程传递 Unlimited-OCR 原始 Markdown（供成员表表格解析）。
 */
final class RpmApplyFormUnlimitedOcrTextExtractorHolder {

    private static final ThreadLocal<String> LAST_RAW_MARKDOWN = new ThreadLocal<>();

    private RpmApplyFormUnlimitedOcrTextExtractorHolder() {
    }

    static void setLastRawMarkdown(String markdown) {
        LAST_RAW_MARKDOWN.set(markdown);
    }

    static String pollLastRawMarkdown() {
        try {
            return LAST_RAW_MARKDOWN.get();
        } finally {
            LAST_RAW_MARKDOWN.remove();
        }
    }
}
