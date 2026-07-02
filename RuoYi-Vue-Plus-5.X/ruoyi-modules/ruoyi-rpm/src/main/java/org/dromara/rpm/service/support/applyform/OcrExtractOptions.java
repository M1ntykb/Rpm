package org.dromara.rpm.service.support.applyform;

import lombok.Getter;
import lombok.experimental.Accessors;
import org.dromara.rpm.domain.RpmApplyFormParseTask;

/**
 * OCR 提取可选参数（进度回调、页数限制等）。
 */
@Getter
@Accessors(fluent = true)
public class OcrExtractOptions {

    private ParseProgressCallback progressCallback;
    private int maxPages;
    private boolean skipMemberRegion;

    public static OcrExtractOptions empty() {
        return new OcrExtractOptions();
    }

    public static OcrExtractOptions from(ParseOptions parseOptions) {
        OcrExtractOptions opts = new OcrExtractOptions();
        if (parseOptions != null) {
            opts.progressCallback = parseOptions.getProgressCallback();
            opts.maxPages = parseOptions.getMaxPages() > 0 ? parseOptions.getMaxPages() : 0;
        }
        return opts;
    }

    public OcrExtractOptions progressCallback(ParseProgressCallback progressCallback) {
        this.progressCallback = progressCallback;
        return this;
    }

    public OcrExtractOptions maxPages(int maxPages) {
        this.maxPages = maxPages;
        return this;
    }

    public OcrExtractOptions skipMemberRegion(boolean skipMemberRegion) {
        this.skipMemberRegion = skipMemberRegion;
        return this;
    }

    /** 上报 OCR 全文阶段进度（30–80）。 */
    public void reportFullPageProgress(int pageIndexZeroBased, int pageCount) {
        if (progressCallback == null || pageCount <= 0) {
            return;
        }
        int progress = 30 + (pageIndexZeroBased + 1) * 50 / pageCount;
        progressCallback.update(RpmApplyFormParseTask.STAGE_OCR_FULL, progress);
    }

    public void reportMemberRegionProgress() {
        if (progressCallback != null) {
            progressCallback.update(RpmApplyFormParseTask.STAGE_OCR_MEMBER, 80);
        }
    }

    public void reportParseTemplateProgress() {
        if (progressCallback != null) {
            progressCallback.update(RpmApplyFormParseTask.STAGE_PARSE_TEMPLATE, 90);
        }
    }
}
