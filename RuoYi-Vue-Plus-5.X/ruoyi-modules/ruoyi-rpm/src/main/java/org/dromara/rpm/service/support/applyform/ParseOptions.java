package org.dromara.rpm.service.support.applyform;

/**
 * 申报表解析选项（M1 预研轻量准备骨架）。
 *
 * <p><strong>评审前准备说明</strong>：
 * 当前仅包含最基础的控制开关，具体字段将在设计评审后根据实际需求扩展。
 * 建议使用 Builder 模式或 Record + wither 风格演进。
 *
 * 参考计划：docs/epics/plans/RPM-EPIC-APPLYFORM-PDF-plan.md Task 1.2
 */
public class ParseOptions {

    /** 是否尝试解析预算表格（M1 默认 false，预算明细暂不自动识别） */
    private boolean parseBudgetTable = false;

    /** 成员数量上限提示（用于提前截断或告警） */
    private int maxMembersHint = 20;

    /** 是否启用宽松模式（允许更多回退文本解析） */
    private boolean lenientMode = true;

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
}
