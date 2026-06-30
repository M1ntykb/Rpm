package org.dromara.rpm.service.support.applyform;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.sourceforge.tess4j.ITesseract;
import net.sourceforge.tess4j.Tesseract;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.config.RpmApplyFormOcrProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.List;

/**
 * 本地 Tesseract OCR（Tess4j）：PDF 渲染为图片后逐页识别。
 * <p>需 tessdata 中含配置语言包（默认 chi_sim+eng）；运行 {@code rpm_install_tesseract.ps1} 可下载到 script/tessdata。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "rpm.apply-form.ocr-tesseract", name = "enabled", havingValue = "true")
public class RpmApplyFormTesseractOcrTextExtractor implements RpmApplyFormOcrTextExtractor {

    private final RpmApplyFormOcrProperties ocrProperties;

    private volatile ITesseract tesseract;
    private volatile Boolean available;
    private volatile String resolvedDatapath;

    @PostConstruct
    void warmUp() {
        if (isAvailable()) {
            log.info("Tesseract OCR initialized datapath={} language={}",
                resolvedDatapath, ocrProperties.getOcrTesseract().getLanguage());
        }
    }

    @Override
    public boolean isAvailable() {
        if (available != null) {
            return available;
        }
        synchronized (this) {
            if (available != null) {
                return available;
            }
            RpmApplyFormOcrProperties.Tesseract cfg = ocrProperties.getOcrTesseract();
            resolvedDatapath = RpmApplyFormTesseractSupport.resolveDatapath(cfg.getDatapath());
            List<String> missing = RpmApplyFormTesseractSupport.missingLanguageFiles(
                resolvedDatapath, cfg.getLanguage());
            if (resolvedDatapath == null) {
                available = false;
                log.warn("Tesseract OCR unavailable: tessdata path not found (configure rpm.apply-form.ocr-tesseract.datapath or run script/shell/rpm_install_tesseract.ps1)");
                return false;
            }
            if (!missing.isEmpty()) {
                available = false;
                log.warn("Tesseract OCR unavailable: missing {} in {}", missing, resolvedDatapath);
                return false;
            }
            try {
                ITesseract engine = createEngine(resolvedDatapath, cfg);
                tesseract = engine;
                available = true;
            } catch (Exception ex) {
                available = false;
                log.warn("Tesseract OCR engine init failed: {}", ex.getMessage());
            }
        }
        return available;
    }

    @Override
    public String extractFromPdf(byte[] pdfBytes) throws IOException {
        if (!isAvailable() || tesseract == null) {
            return "";
        }
        RpmApplyFormOcrProperties.Tesseract cfg = ocrProperties.getOcrTesseract();
        int maxPages = cfg.getMaxPages() > 0 ? cfg.getMaxPages() : 15;
        float renderDpi = cfg.getDpi() > 0 ? cfg.getDpi() : 200f;

        StringBuilder sb = new StringBuilder();
        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            PDFRenderer renderer = new PDFRenderer(document);
            int pageCount = Math.min(document.getNumberOfPages(), maxPages);
            int defaultPsm = cfg.getPageSegMode() > 0 ? cfg.getPageSegMode() : 3;
            for (int page = 0; page < pageCount; page++) {
                BufferedImage image = renderer.renderImageWithDPI(page, renderDpi);
                String pageText = tesseract.doOCR(image);
                if (page == 0) {
                    pageText = mergePageOcrTexts(pageText,
                        ocrPageWithPsm(image, 4, defaultPsm),
                        ocrPageWithPsm(image, 6, defaultPsm));
                }
                if (StringUtils.isNotBlank(pageText)) {
                    sb.append(pageText.trim()).append('\n');
                }
                if (image != null) {
                    image.flush();
                }
            }
        } catch (Exception ex) {
            log.warn("Tesseract OCR failed on PDF: {}", ex.getMessage());
            throw new IOException("Tesseract OCR failed: " + ex.getMessage(), ex);
        }
        return sb.toString().trim();
    }

    @Override
    public String extractMemberRegionFromPdf(byte[] pdfBytes) throws IOException {
        if (!isAvailable() || tesseract == null) {
            return "";
        }
        RpmApplyFormOcrProperties.Tesseract cfg = ocrProperties.getOcrTesseract();
        if (!cfg.isMemberRegionEnabled()) {
            return "";
        }
        float dpi = cfg.getMemberRegionDpi() > 0 ? cfg.getMemberRegionDpi() : 450f;
        int regionPsm = cfg.getMemberRegionPageSegMode() > 0 ? cfg.getMemberRegionPageSegMode() : 4;
        int defaultPsm = cfg.getPageSegMode() > 0 ? cfg.getPageSegMode() : 3;
        int hintPage = Math.max(0, cfg.getMemberRegionPage());

        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            PDFRenderer renderer = new PDFRenderer(document);
            int lastPage = document.getNumberOfPages() - 1;
            int bestScore = 0;
            java.util.List<String> candidateTexts = new java.util.ArrayList<>();
            java.util.List<Integer> candidateScores = new java.util.ArrayList<>();

            int maxPages = cfg.getMaxPages() > 0 ? cfg.getMaxPages() : 15;
            for (int pageIndex : pagesToScan(hintPage, lastPage, maxPages)) {
                BufferedImage page = renderer.renderImageWithDPI(pageIndex, dpi);
                for (RpmApplyFormMemberRegionOcrSelector.Band band : bandsForPage(pageIndex, hintPage, cfg)) {
                    BufferedImage crop = RpmApplyFormMemberRegionCropper.cropByHeightRatio(
                        page, band.top(), band.bottom());
                    if (crop == null) {
                        continue;
                    }
                    BufferedImage prepared = RpmApplyFormOcrImagePreprocessor.forMemberRegion(crop);
                    String merged = mergePageOcrTexts(
                        ocrPageWithPsm(prepared, regionPsm, defaultPsm),
                        ocrPageWithPsm(prepared, 6, defaultPsm),
                        ocrPageWithPsm(prepared, 11, defaultPsm));
                    int score = RpmApplyFormMemberRegionOcrSelector.score(merged);
                    if (score > bestScore) {
                        bestScore = score;
                    }
                    if (RpmApplyFormMemberRegionOcrSelector.isUsable(score)) {
                        candidateTexts.add(merged);
                        candidateScores.add(score);
                    }
                    // 高 DPI 成员区裁剪图占用大块图像缓冲，单 band 处理完立即释放，避免多页累积 OOM
                    if (prepared != null) {
                        prepared.flush();
                    }
                    if (crop != null) {
                        crop.flush();
                    }
                }
                if (page != null) {
                    page.flush();
                }
            }
            if (!RpmApplyFormMemberRegionOcrSelector.isUsable(bestScore) || candidateTexts.isEmpty()) {
                return "";
            }
            int threshold = Math.max(4, (int) (bestScore * 0.55));
            java.util.LinkedHashSet<String> mergedLines = new java.util.LinkedHashSet<>();
            for (int i = 0; i < candidateTexts.size(); i++) {
                if (candidateScores.get(i) >= threshold) {
                    for (String line : candidateTexts.get(i).split("\\R")) {
                        String trimmed = line.trim();
                        if (!trimmed.isEmpty()) {
                            mergedLines.add(trimmed);
                        }
                    }
                }
            }
            StringBuilder mergedText = new StringBuilder();
            for (String line : mergedLines) {
                mergedText.append(line).append('\n');
            }
            String bestText = mergedText.toString().trim();
            if (StringUtils.isBlank(bestText)) {
                return "";
            }
            log.debug("Member region OCR selected score={} candidates={} len={}",
                bestScore, candidateTexts.size(), bestText.length());
            return RpmApplyFormOcrTextNormalizer.wrapMemberRegionOcr(bestText);
        } catch (Exception ex) {
            // 仅记录不抛出：成员区 OCR 失败时降级为「未识别」，由上层 parseNotes 提示人工核对
            log.warn("Member region OCR failed, fallback to empty: dpi={} regionPsm={} hintPage={} msg={}",
                cfg.getMemberRegionDpi(), cfg.getMemberRegionPageSegMode(), cfg.getMemberRegionPage(),
                ex.getMessage());
            return "";
        }
    }

    private static int[] pagesToScan(int hintPage, int lastPage, int maxPages) {
        java.util.LinkedHashSet<Integer> pages = new java.util.LinkedHashSet<>();
        pages.add(Math.min(hintPage, lastPage));
        if (hintPage > 0) {
            pages.add(hintPage - 1);
        }
        if (hintPage < lastPage) {
            pages.add(hintPage + 1);
        }
        int scanLimit = Math.min(lastPage, Math.max(0, maxPages - 1));
        for (int i = 0; i <= scanLimit; i++) {
            pages.add(i);
        }
        return pages.stream().mapToInt(Integer::intValue).toArray();
    }

    private static RpmApplyFormMemberRegionOcrSelector.Band[] bandsForPage(
        int pageIndex, int hintPage, RpmApplyFormOcrProperties.Tesseract cfg) {
        if (pageIndex == hintPage && cfg.getMemberRegionTopRatio() > 0 && cfg.getMemberRegionBottomRatio() > cfg.getMemberRegionTopRatio()) {
            return concatBands(
                new RpmApplyFormMemberRegionOcrSelector.Band(cfg.getMemberRegionTopRatio(), cfg.getMemberRegionBottomRatio()),
                RpmApplyFormMemberRegionOcrSelector.defaultBands());
        }
        return RpmApplyFormMemberRegionOcrSelector.defaultBands();
    }

    private static RpmApplyFormMemberRegionOcrSelector.Band[] concatBands(
        RpmApplyFormMemberRegionOcrSelector.Band first, RpmApplyFormMemberRegionOcrSelector.Band[] rest) {
        RpmApplyFormMemberRegionOcrSelector.Band[] out = new RpmApplyFormMemberRegionOcrSelector.Band[rest.length + 1];
        out[0] = first;
        System.arraycopy(rest, 0, out, 1, rest.length);
        return out;
    }

    private String ocrPageWithPsm(BufferedImage image, int psm, int restorePsm) {
        if (!(tesseract instanceof Tesseract engine)) {
            return "";
        }
        engine.setPageSegMode(psm);
        try {
            return engine.doOCR(image);
        } catch (Exception ex) {
            log.debug("Tesseract OCR page psm={} failed: {}", psm, ex.getMessage());
            return "";
        } finally {
            engine.setPageSegMode(restorePsm > 0 ? restorePsm : 3);
        }
    }

    private static String mergePageOcrTexts(String... texts) {
        java.util.LinkedHashSet<String> lines = new java.util.LinkedHashSet<>();
        for (String text : texts) {
            if (StringUtils.isBlank(text)) {
                continue;
            }
            for (String line : text.split("\\R")) {
                String trimmed = line.trim();
                if (!trimmed.isEmpty()) {
                    lines.add(trimmed);
                }
            }
        }
        StringBuilder sb = new StringBuilder();
        for (String line : lines) {
            sb.append(line).append('\n');
        }
        return sb.toString();
    }

    private static ITesseract createEngine(String datapath, RpmApplyFormOcrProperties.Tesseract cfg) {
        Tesseract engine = new Tesseract();
        engine.setDatapath(datapath);
        String lang = StringUtils.isNotBlank(cfg.getLanguage()) ? cfg.getLanguage() : "chi_sim+eng";
        engine.setLanguage(lang);
        int psm = cfg.getPageSegMode();
        engine.setPageSegMode(psm > 0 ? psm : 3);
        return engine;
    }
}
