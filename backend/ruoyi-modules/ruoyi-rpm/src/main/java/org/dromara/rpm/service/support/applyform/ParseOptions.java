package org.dromara.rpm.service.support.applyform;

/**
 * 申报表解析选项。
 */
public class ParseOptions {

    /** 是否尝试解析预算表格（默认 true） */
    private boolean parseBudgetTable = true;

    /** 成员数量上限提示 */
    private int maxMembersHint = 10;

    /** 是否启用宽松模式 */
    private boolean lenientMode = true;

    /** 扫描 PDF 是否在文本层不足时尝试 OCR（需部署 OCR 实现，默认 false） */
    private boolean enableOcr = false;

    /** OCR 最大页数（0=使用引擎默认） */
    private int maxPages = 0;

    /** 异步任务进度回调（同步入口可为 null） */
    private ParseProgressCallback progressCallback;

    public static ParseOptions defaults() {
        return new ParseOptions();
    }

    public boolean isParseBudgetTable() {
        return parseBudgetTable;
    }

    public ParseOptions setParseBudgetTable(boolean parseBudgetTable) {
        this.parseBudgetTable = parseBudgetTable;
        return this;
    }

    public int getMaxMembersHint() {
        return maxMembersHint;
    }

    public ParseOptions setMaxMembersHint(int maxMembersHint) {
        this.maxMembersHint = maxMembersHint;
        return this;
    }

    public boolean isLenientMode() {
        return lenientMode;
    }

    public ParseOptions setLenientMode(boolean lenientMode) {
        this.lenientMode = lenientMode;
        return this;
    }

    public boolean isEnableOcr() {
        return enableOcr;
    }

    public ParseOptions setEnableOcr(boolean enableOcr) {
        this.enableOcr = enableOcr;
        return this;
    }

    public int getMaxPages() {
        return maxPages;
    }

    public ParseOptions setMaxPages(int maxPages) {
        this.maxPages = maxPages;
        return this;
    }

    public ParseProgressCallback getProgressCallback() {
        return progressCallback;
    }

    public ParseOptions setProgressCallback(ParseProgressCallback progressCallback) {
        this.progressCallback = progressCallback;
        return this;
    }
}
