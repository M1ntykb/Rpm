package org.dromara.rpm.service.support.applyform;

/**
 * 申报表解析选项。
 */
public class ParseOptions {

    /** 是否尝试解析预算表格（默认 false） */
    private boolean parseBudgetTable = false;

    /** 成员数量上限提示 */
    private int maxMembersHint = 20;

    /** 是否启用宽松模式 */
    private boolean lenientMode = true;

    /** 扫描 PDF 是否在文本层不足时尝试 OCR（需部署 OCR 实现，默认 false） */
    private boolean enableOcr = false;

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
}
