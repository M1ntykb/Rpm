package org.dromara.rpm.service.support.applyform;

import lombok.extern.slf4j.Slf4j;
import org.dromara.rpm.config.RpmApplyFormOcrProperties;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * OCR 引擎路由：按 {@code rpm.apply-form.ocr-engine} 选择 Tesseract / Unlimited / composite。
 */
@Slf4j
@Primary
@Component
public class RpmApplyFormDelegatingOcrTextExtractor implements RpmApplyFormOcrTextExtractor {

    private final RpmApplyFormOcrProperties properties;
    private final ObjectProvider<RpmApplyFormTesseractOcrTextExtractor> tesseractProvider;
    private final ObjectProvider<RpmApplyFormUnlimitedOcrTextExtractor> unlimitedProvider;

    public RpmApplyFormDelegatingOcrTextExtractor(
        RpmApplyFormOcrProperties properties,
        ObjectProvider<RpmApplyFormTesseractOcrTextExtractor> tesseractProvider,
        ObjectProvider<RpmApplyFormUnlimitedOcrTextExtractor> unlimitedProvider) {
        this.properties = properties;
        this.tesseractProvider = tesseractProvider;
        this.unlimitedProvider = unlimitedProvider;
    }

    /** 当前生效的引擎 ID（用于缓存键）。 */
    public String resolveActiveEngineId() {
        RpmApplyFormOcrTextExtractor delegate = resolveDelegate(false);
        return delegate != null ? delegate.engineId() : RpmApplyFormOcrEngineIds.STUB;
    }

    @Override
    public String engineId() {
        return resolveActiveEngineId();
    }

    @Override
    public String engineDisplayName() {
        RpmApplyFormOcrTextExtractor delegate = resolveDelegate(false);
        return delegate != null ? delegate.engineDisplayName() : "未配置";
    }

    @Override
    public boolean isAvailable() {
        RpmApplyFormOcrTextExtractor delegate = resolveDelegate(false);
        return delegate != null && delegate.isAvailable();
    }

    @Override
    public boolean supportsSinglePassMember() {
        RpmApplyFormOcrTextExtractor delegate = resolveDelegate(false);
        return delegate != null && delegate.supportsSinglePassMember();
    }

    @Override
    public String extractFromPdf(byte[] pdfBytes, OcrExtractOptions opts) throws IOException {
        RpmApplyFormOcrTextExtractor delegate = resolveDelegate(true);
        if (delegate == null) {
            return "";
        }
        return delegate.extractFromPdf(pdfBytes, opts);
    }

    @Override
    public String extractMemberRegionFromPdf(byte[] pdfBytes, OcrExtractOptions opts) throws IOException {
        RpmApplyFormOcrTextExtractor delegate = resolveDelegate(true);
        if (delegate == null) {
            return "";
        }
        return delegate.extractMemberRegionFromPdf(pdfBytes, opts);
    }

    private RpmApplyFormOcrTextExtractor resolveDelegate(boolean logFallback) {
        String mode = properties.getOcrEngine() == null ? "tesseract" : properties.getOcrEngine().trim().toLowerCase();
        RpmApplyFormUnlimitedOcrTextExtractor unlimited = unlimitedProvider.getIfAvailable();
        RpmApplyFormTesseractOcrTextExtractor tesseract = tesseractProvider.getIfAvailable();

        return switch (mode) {
            case "unlimited" -> pick(unlimited, tesseract, logFallback, "unlimited 不可用，无 fallback");
            case "composite" -> {
                if (unlimited != null && unlimited.isAvailable()) {
                    yield unlimited;
                }
                if (logFallback && unlimited != null) {
                    log.debug("composite: Unlimited 不可用，fallback Tesseract");
                }
                yield pick(tesseract, null, logFallback, "composite 无可用引擎");
            }
            default -> pick(tesseract, null, logFallback, "tesseract 不可用");
        };
    }

    private static RpmApplyFormOcrTextExtractor pick(
        RpmApplyFormOcrTextExtractor primary,
        RpmApplyFormOcrTextExtractor fallback,
        boolean logFallback,
        String unavailableMsg) {
        if (primary != null && primary.isAvailable()) {
            return primary;
        }
        if (fallback != null && fallback.isAvailable()) {
            if (logFallback) {
                log.debug("OCR engine fallback to {}", fallback.engineId());
            }
            return fallback;
        }
        if (logFallback && primary != null) {
            log.debug(unavailableMsg);
        }
        return null;
    }
}
