package org.dromara.rpm.service.support.applyform;

import org.dromara.rpm.config.RpmApplyFormOcrProperties;
import org.dromara.rpm.service.support.applyform.ocr.unlimited.RpmApplyFormUnlimitedOcrOutputAdapter;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 按 OCR 引擎选择文本归一化策略。
 */
@Component
public class RpmApplyFormOcrTextPipeline {

    private final RpmApplyFormOcrProperties ocrProperties;

    public RpmApplyFormOcrTextPipeline(RpmApplyFormOcrProperties ocrProperties) {
        this.ocrProperties = ocrProperties;
    }

    public String normalizeForTemplate(String rawText, String engineId) {
        if (RpmApplyFormOcrEngineIds.UNLIMITED.equals(engineId)) {
            String plain = RpmApplyFormUnlimitedOcrOutputAdapter.toPlainText(rawText);
            return RpmApplyFormOcrTextNormalizer.forTemplate(plain);
        }
        return RpmApplyFormOcrTextNormalizer.forTemplate(rawText);
    }

    public String extractMemberBlock(String rawText, String engineId) {
        if (RpmApplyFormOcrEngineIds.UNLIMITED.equals(engineId)) {
            return RpmApplyFormUnlimitedOcrOutputAdapter.toPlainText(rawText);
        }
        return RpmApplyFormOcrTextNormalizer.extractMemberBlock(rawText);
    }

    public List<org.dromara.rpm.domain.bo.RpmProjectMemberBo> extractMarkdownMembers(String rawMarkdown) {
        return RpmApplyFormMarkdownMemberExtractor.extractMembers(rawMarkdown);
    }

    public boolean isMemberRegionFallbackOnly() {
        return ocrProperties.getOcrTesseract().isMemberRegionFallbackOnly();
    }

    public int memberRegionFallbackMinMembers() {
        return ocrProperties.getOcrTesseract().getMemberRegionFallbackMinMembers();
    }

    public boolean isMemberRegionEnabled() {
        return ocrProperties.getOcrTesseract().isMemberRegionEnabled();
    }
}
