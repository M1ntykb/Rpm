package org.dromara.rpm.service.support.applyform;

import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.domain.bo.RpmProjectMemberBo;
import org.dromara.rpm.domain.convert.RpmApplyFormParseConvert;
import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 华北有色《科技研发项目申报表》docx 样表（与系统申报弹窗字段对齐）文本解析。
 */
public final class RpmApplyFormTemplateParser {

    private static final String TEMPLATE_NAME_DOCX = "华北有色科技研发项目申报表(docx)";
    private static final String TEMPLATE_NAME_DOC = "华北有色科技研发项目申报表(doc)";

    private static final Pattern REPORTING_UNIT_WITH_DATE = Pattern.compile(
        "填报单位[：:]\\s*(.+?)\\s*(\\d{4})\\s*年\\s*(\\d{1,2})\\s*月\\s*(\\d{1,2})\\s*日");
    private static final Pattern REPORTING_UNIT_BEFORE_PROJECT = Pattern.compile(
        "填报单位[：:]\\s*(.+?)\\s+项目名称");
    private static final Pattern REPORTING_UNIT_BUDGET = Pattern.compile(
        "填报单位[：:]\\s*(.+?)\\s+金额单位");
    private static final Pattern PROJECT_NAME = Pattern.compile("项目名称\\s*(.+?)\\s*项目负责人");
    private static final Pattern LEADER_NAME = Pattern.compile("项目负责人\\s*(.+?)\\s*项目总经费");
    private static final Pattern TOTAL_BUDGET_WAN = Pattern.compile("项目总经费[（(]万元[）)]\\s*([\\d.]+)?\\s*申请经费");
    private static final Pattern APPLIED_BUDGET_WAN = Pattern.compile("申请经费[（(]万元[）)]\\s*([\\d.]+)?\\s*计划起止时间");
    private static final Pattern PLAN_PERIOD = Pattern.compile("计划起止时间\\s*(\\d{4})\\.(\\d{1,2})\\s*[-—~至到]+\\s*(\\d{4})\\.(\\d{1,2})");

    private static final Pattern OCR_REPORTING_UNIT_WITH_DATE = Pattern.compile(
        ocrKeyword("填报单位") + "[：:]\\s*(.+?)\\s*(\\d{4})\\s*年\\s*(\\d{1,2})\\s*月\\s*(\\d{1,2})\\s*日");
    private static final Pattern OCR_REPORTING_UNIT_BEFORE_PROJECT = Pattern.compile(
        ocrKeyword("填报单位") + "[：:]\\s*(.+?)\\s+" + ocrKeyword("项目名称"));
    private static final Pattern OCR_PROJECT_NAME = Pattern.compile(
        ocrKeyword("项目名称") + "\\s*(.+?)\\s*" + ocrKeyword("项目负责人"));
    private static final Pattern OCR_LEADER_NAME = Pattern.compile(
        ocrKeyword("项目负责人") + "\\s*(.+?)\\s*" + ocrKeyword("项目总经费"));
    private static final Pattern OCR_TOTAL_BUDGET_WAN = Pattern.compile(
        ocrKeyword("项目总经费") + "[（(]万元[）)]\\s*([\\d.]+)?\\s*" + ocrKeyword("申请经费"));
    private static final Pattern OCR_APPLIED_BUDGET_WAN = Pattern.compile(
        ocrKeyword("申请经费") + "[（(]万元[）)]\\s*([\\d.]+)?\\s*" + ocrKeyword("计划起止时间"));
    private static final Pattern OCR_PLAN_PERIOD = Pattern.compile(
        ocrKeyword("计划起止时间") + "\\s*(\\d{4})\\.(\\d{1,2})\\s*[-—~至到]+\\s*(\\d{4})\\.(\\d{1,2})");

    private record SectionRule(String fieldKey, List<String> startKeywords, String endKeyword) {
    }

    private static final List<SectionRule> SECTIONS = List.of(
        new SectionRule("backgroundNecessity",
            List.of("项目研究的主要目的、意义和必要性", "主要目的、意义和必要性"),
            "项目研究工作基础及条件"),
        new SectionRule("researchFoundation", List.of("项目研究工作基础及条件"), "项目进度安排"),
        new SectionRule("progressPlan", List.of("项目进度安排"), "研究目标"),
        new SectionRule("expectedTarget", List.of("研究目标"), "主要研究开发内容"),
        new SectionRule("researchSummary", List.of("主要研究开发内容"), "项目创新点及拟解决的关键技术问题"),
        new SectionRule("innovationPoints",
            List.of("项目创新点及拟解决的关键技术问题", "创新点及拟解决的关键技术问题"),
            "研究方法和工艺技术路线"),
        new SectionRule("technicalRoute", List.of("研究方法和工艺技术路线"), "预期的经济、社会效益分析及成果应用、产业化衔接情况"),
        new SectionRule("expectedBenefits", List.of("预期的经济、社会效益分析及成果应用、产业化衔接情况"), "项目组主要成员情况")
    );

    private RpmApplyFormTemplateParser() {
    }

    public static String templateNameForDocx() {
        return TEMPLATE_NAME_DOCX;
    }

    public static String templateNameForDoc() {
        return TEMPLATE_NAME_DOC;
    }

    public static RpmApplyFormParseVo parse(String rawText) {
        return parse(rawText, null, false);
    }

    public static RpmApplyFormParseVo parse(String rawText, List<RpmProjectMemberBo> tableMembers) {
        return parse(rawText, tableMembers, false);
    }

    /** OCR 路径：关键词与封面 regex 允许字符间空格。 */
    public static RpmApplyFormParseVo parseOcr(String rawText, List<RpmProjectMemberBo> tableMembers) {
        return parse(rawText, tableMembers, true);
    }

    private static RpmApplyFormParseVo parse(String rawText, List<RpmProjectMemberBo> tableMembers, boolean ocrMode) {
        RpmApplyFormParseVo vo = new RpmApplyFormParseVo();
        vo.setTemplateName(TEMPLATE_NAME_DOCX);
        if (StringUtils.isBlank(rawText)) {
            vo.getParseNotes().add("文档文本为空，无法识别");
            return vo;
        }
        String text = normalize(rawText);

        if (ocrMode) {
            parseReportingUnitOcr(text, vo);
        } else {
            parseReportingUnit(text, vo);
        }

        Matcher pn = (ocrMode ? OCR_PROJECT_NAME : PROJECT_NAME).matcher(text);
        if (pn.find()) {
            vo.setProjectName(collapseFieldValue(pn.group(1)));
        }

        Matcher leader = (ocrMode ? OCR_LEADER_NAME : LEADER_NAME).matcher(text);
        if (leader.find()) {
            vo.setLeaderName(collapseFieldValue(leader.group(1)));
        }

        Matcher totalWan = (ocrMode ? OCR_TOTAL_BUDGET_WAN : TOTAL_BUDGET_WAN).matcher(text);
        if (totalWan.find() && StringUtils.isNotBlank(totalWan.group(1))) {
            vo.setTotalBudgetWan(new BigDecimal(totalWan.group(1).trim()));
        }

        Matcher appliedWan = (ocrMode ? OCR_APPLIED_BUDGET_WAN : APPLIED_BUDGET_WAN).matcher(text);
        if (appliedWan.find() && StringUtils.isNotBlank(appliedWan.group(1))) {
            vo.setAppliedBudgetWan(new BigDecimal(appliedWan.group(1).trim()));
        }

        Matcher period = (ocrMode ? OCR_PLAN_PERIOD : PLAN_PERIOD).matcher(text);
        if (period.find()) {
            vo.setPlanStartDate(yearMonthToStart(period.group(1), period.group(2)));
            vo.setPlanEndDate(yearMonthToEnd(period.group(3), period.group(4)));
        }

        for (SectionRule rule : SECTIONS) {
            String content = ocrMode
                ? extractSectionOcr(text, rule.startKeywords(), rule.endKeyword())
                : extractSection(text, rule.startKeywords(), rule.endKeyword());
            applySection(vo, rule.fieldKey(), content);
        }

        if (tableMembers != null && !tableMembers.isEmpty()) {
            vo.setMemberList(RpmApplyFormParseConvert.toMemberVos(tableMembers));
        } else {
            parseMembers(text, vo, ocrMode);
        }
        if (ocrMode) {
            applyOcrFallbackFields(text, vo);
        }
        refreshSectionBoundaries(vo);
        sanitizeStructuredFields(vo);
        fillRecognizedFields(vo);
        if (vo.getRecognizedFields().values().stream().noneMatch(Boolean::booleanValue)) {
            vo.getParseNotes().add(ocrMode
                ? "OCR 未匹配到已知模板字段，请人工核对或改传 docx"
                : "未匹配到已知模板字段，请确认附件为华北有色 docx 申报表样表");
        }
        return vo;
    }

    /** 表格结构补全：标签列匹配时以表格内容为准（覆盖文本流误截）。 */
    public static void tryFillSectionFromLabelValue(RpmApplyFormParseVo vo, String label, String value) {
        if (StringUtils.isBlank(value) || StringUtils.isBlank(label)) {
            return;
        }
        String trimmed = trimSection(StringUtils.trim(value));
        if (StringUtils.isBlank(trimmed)) {
            return;
        }
        for (SectionRule rule : SECTIONS) {
            if (labelContainsStart(label, rule.startKeywords())) {
                applySection(vo, rule.fieldKey(), trimmed);
                return;
            }
        }
    }

    /** 表格单行「标签+正文」同格（.doc 常见）：以表格内容为准并覆盖文本流结果。 */
    public static void tryFillSectionFromSingleCellRow(RpmApplyFormParseVo vo, String cellText) {
        if (StringUtils.isBlank(cellText)) {
            return;
        }
        String normalized = normalize(cellText);
        for (SectionRule rule : SECTIONS) {
            for (String startKeyword : rule.startKeywords()) {
                if (!normalized.startsWith(startKeyword)) {
                    continue;
                }
                String content = extractSectionFromPrepared(normalized, 0, startKeyword.length(), rule.endKeyword(), rule.fieldKey());
                if (StringUtils.isNotBlank(content)) {
                    applySection(vo, rule.fieldKey(), content);
                    return;
                }
            }
        }
    }

    public static void tryFillSectionFromMergedCell(RpmApplyFormParseVo vo, String cellText) {
        if (StringUtils.isBlank(cellText)) {
            return;
        }
        String normalized = normalize(cellText);
        for (SectionRule rule : SECTIONS) {
            if (StringUtils.isNotBlank(readSection(vo, rule.fieldKey()))) {
                continue;
            }
            for (String startKeyword : rule.startKeywords()) {
                int idx = normalized.indexOf(startKeyword);
                if (idx < 0) {
                    continue;
                }
                String content = extractSectionFromPrepared(normalized, idx, startKeyword.length(), rule.endKeyword(), rule.fieldKey());
                if (StringUtils.isNotBlank(content)) {
                    applySection(vo, rule.fieldKey(), content);
                    break;
                }
            }
        }
    }

    /** 解析完成后统一裁剪各正文段，避免误将后续章节并入当前字段。 */
    public static void refreshSectionBoundaries(RpmApplyFormParseVo vo) {
        for (SectionRule rule : SECTIONS) {
            String current = readSection(vo, rule.fieldKey());
            if (StringUtils.isNotBlank(current)) {
                applySection(vo, rule.fieldKey(), current);
            }
        }
    }

    static boolean isNotBlank(String s) {
        return StringUtils.isNotBlank(s);
    }

    private static boolean labelContainsStart(String label, List<String> startKeywords) {
        for (String kw : startKeywords) {
            if (label.contains(kw)) {
                return true;
            }
        }
        return false;
    }

    private static String readSection(RpmApplyFormParseVo vo, String fieldKey) {
        return switch (fieldKey) {
            case "backgroundNecessity" -> vo.getBackgroundNecessity();
            case "researchFoundation" -> vo.getResearchFoundation();
            case "progressPlan" -> vo.getProgressPlan();
            case "expectedTarget" -> vo.getExpectedTarget();
            case "researchSummary" -> vo.getResearchSummary();
            case "innovationPoints" -> vo.getInnovationPoints();
            case "technicalRoute" -> vo.getTechnicalRoute();
            case "expectedBenefits" -> vo.getExpectedBenefits();
            default -> null;
        };
    }

    private static final Pattern BARE_PLAN_PERIOD = Pattern.compile(
        "(\\d{4})\\.(\\d{1,2})\\s*[-—~至到]+\\s*(\\d{4})\\.(\\d{1,2})");

    /** 金额字段合理上限（万元）：超出视为模型/OCR 识别异常，不落业务数据 */
    private static final BigDecimal MAX_PLAUSIBLE_BUDGET_WAN = new BigDecimal("1000000");
    private static final int MIN_PLAUSIBLE_YEAR = 1990;
    private static final int MAX_PLAUSIBLE_YEAR = 2100;

    /**
     * 结构化字段格式校验（LLM01/LLM05 加固）：金额/日期明显异常时剔除并标记人工复核，
     * 防止模型被注入或误识别产生的失控值静默落入业务数据。
     */
    private static void sanitizeStructuredFields(RpmApplyFormParseVo vo) {
        if (vo.getTotalBudgetWan() != null && isImplausibleBudget(vo.getTotalBudgetWan())) {
            vo.getParseNotes().add("项目总经费识别值异常（" + vo.getTotalBudgetWan() + " 万元），已剔除，需人工复核");
            markReviewField(vo, "totalBudgetWan");
            vo.setTotalBudgetWan(null);
        }
        if (vo.getAppliedBudgetWan() != null && isImplausibleBudget(vo.getAppliedBudgetWan())) {
            vo.getParseNotes().add("申请经费识别值异常（" + vo.getAppliedBudgetWan() + " 万元），已剔除，需人工复核");
            markReviewField(vo, "appliedBudgetWan");
            vo.setAppliedBudgetWan(null);
        }
        vo.setApplyFillDate(plausibleDateOrNull(vo.getApplyFillDate(), "填报日期", "applyFillDate", vo));
        vo.setPlanStartDate(plausibleDateOrNull(vo.getPlanStartDate(), "计划开始时间", "planStartDate", vo));
        vo.setPlanEndDate(plausibleDateOrNull(vo.getPlanEndDate(), "计划结束时间", "planEndDate", vo));
        if (vo.getPlanStartDate() != null && vo.getPlanEndDate() != null
            && vo.getPlanEndDate().compareTo(vo.getPlanStartDate()) < 0) {
            vo.getParseNotes().add("计划起止时间顺序异常（" + vo.getPlanStartDate() + " ~ "
                + vo.getPlanEndDate() + "），需人工复核");
            markReviewField(vo, "planStartDate");
            markReviewField(vo, "planEndDate");
        }
    }

    private static void markReviewField(RpmApplyFormParseVo vo, String fieldKey) {
        if (!vo.getReviewFields().contains(fieldKey)) {
            vo.getReviewFields().add(fieldKey);
        }
    }

    private static boolean isImplausibleBudget(BigDecimal value) {
        return value.signum() < 0 || value.compareTo(MAX_PLAUSIBLE_BUDGET_WAN) > 0;
    }

    private static String plausibleDateOrNull(String isoDate, String fieldLabel, String fieldKey, RpmApplyFormParseVo vo) {
        if (StringUtils.isBlank(isoDate) || isoDate.length() < 4) {
            return isoDate;
        }
        int year;
        try {
            year = Integer.parseInt(isoDate.substring(0, 4));
        } catch (NumberFormatException ex) {
            return isoDate;
        }
        if (year < MIN_PLAUSIBLE_YEAR || year > MAX_PLAUSIBLE_YEAR) {
            vo.getParseNotes().add(fieldLabel + "识别值异常（" + isoDate + "），已剔除，需人工复核");
            markReviewField(vo, fieldKey);
            return null;
        }
        return isoDate;
    }

    /** OCR 封面表格常丢失时，从预算表行等位置补全项目名称。 */
    private static void applyOcrFallbackFields(String text, RpmApplyFormParseVo vo) {
        if (StringUtils.isBlank(vo.getProjectName())) {
            String fromBudget = extractProjectNameBeforeBudget(text);
            if (StringUtils.isNotBlank(fromBudget)) {
                vo.setProjectName(fromBudget);
            }
        }
        if (StringUtils.isBlank(vo.getPlanStartDate())) {
            Matcher period = BARE_PLAN_PERIOD.matcher(text);
            if (period.find()) {
                vo.setPlanStartDate(yearMonthToStart(period.group(1), period.group(2)));
                vo.setPlanEndDate(yearMonthToEnd(period.group(3), period.group(4)));
            }
        }
    }

    private static String extractProjectNameBeforeBudget(String text) {
        Matcher m = Pattern.compile("([\\u4e00-\\u9fff·]{4,30}?)科研项目费用预算表").matcher(text);
        if (!m.find()) {
            return null;
        }
        String candidate = collapseFieldValue(m.group(1));
        if (StringUtils.isBlank(candidate)) {
            return null;
        }
        int mgmt = candidate.indexOf("管理系统");
        if (mgmt >= 0) {
            int start = candidate.lastIndexOf("科研项目", mgmt);
            if (start >= 0) {
                return StringUtils.trim(candidate.substring(start, mgmt + "管理系统".length()));
            }
            return StringUtils.trim(candidate.substring(Math.max(0, mgmt - 12), mgmt + "管理系统".length()));
        }
        return candidate;
    }

    private static void applySection(RpmApplyFormParseVo vo, String fieldKey, String content) {
        content = boundSectionContent(content, fieldKey);
        if (StringUtils.isBlank(content)) {
            return;
        }
        switch (fieldKey) {
            case "backgroundNecessity" -> vo.setBackgroundNecessity(content);
            case "researchFoundation" -> vo.setResearchFoundation(content);
            case "progressPlan" -> vo.setProgressPlan(content);
            case "expectedTarget" -> vo.setExpectedTarget(content);
            case "researchSummary" -> vo.setResearchSummary(content);
            case "innovationPoints" -> vo.setInnovationPoints(content);
            case "technicalRoute" -> vo.setTechnicalRoute(content);
            case "expectedBenefits" -> vo.setExpectedBenefits(content);
            default -> {
            }
        }
    }

    private static String extractSection(String text, List<String> startKeywords, String endKeyword) {
        for (String startKeyword : startKeywords) {
            int idx = text.indexOf(startKeyword);
            if (idx < 0) {
                continue;
            }
            String content = extractSectionFromPrepared(text, idx, startKeyword.length(), endKeyword, ruleFieldKey(startKeywords, startKeyword));
            if (StringUtils.isNotBlank(content)) {
                return content;
            }
        }
        return null;
    }

    private static String extractSectionOcr(String text, List<String> startKeywords, String endKeyword) {
        String prepared = RpmApplyFormOcrTextNormalizer.prepareRaw(text);
        for (String startKeyword : startKeywords) {
            int idx = indexKeywordInPrepared(prepared, startKeyword);
            if (idx < 0) {
                continue;
            }
            String content = extractSectionFromPrepared(prepared, idx, startKeyword.length(), endKeyword, ruleFieldKey(startKeywords, startKeyword));
            if (StringUtils.isNotBlank(content)) {
                return content;
            }
        }
        return null;
    }

    private static String ruleFieldKey(List<String> startKeywords, String startKeyword) {
        for (SectionRule rule : SECTIONS) {
            if (rule.startKeywords().contains(startKeyword)) {
                return rule.fieldKey();
            }
        }
        return null;
    }

    /** 在同一字符串上定位结束锚点并截取，避免 fuzzyIndexOf 与原文 index 不一致导致正文被截断。 */
    private static String extractSectionFromPrepared(String text, int idx, int keywordLen, String endKeyword, String fieldKey) {
        int contentStart = resolveContentStart(text, idx + keywordLen);
        if (contentStart < 0) {
            return null;
        }
        int end = findSectionContentEnd(text, contentStart, endKeyword, fieldKey);
        return trimSection(text.substring(contentStart, end));
    }

    private static String boundSectionContent(String content, String fieldKey) {
        if (StringUtils.isBlank(content)) {
            return content;
        }
        String normalized = normalize(content);
        int end = findSectionContentEnd(normalized, 0, null, fieldKey);
        if (end >= normalized.length()) {
            return trimSection(normalized);
        }
        return trimSection(normalized.substring(0, end));
    }

    private static int findSectionContentEnd(String text, int contentStart, String primaryEndKeyword, String fieldKey) {
        int end = text.length();
        if (StringUtils.isNotBlank(primaryEndKeyword)) {
            int found = findSectionHeaderIndex(text, contentStart, primaryEndKeyword);
            if (found >= 0) {
                end = found;
            }
        }
        int sectionIdx = sectionIndex(fieldKey);
        if (sectionIdx < 0) {
            return end;
        }
        for (int i = sectionIdx + 1; i < SECTIONS.size(); i++) {
            SectionRule later = SECTIONS.get(i);
            for (String keyword : later.startKeywords()) {
                int found = findSectionHeaderIndex(text, contentStart, keyword);
                if (found >= 0 && found < end) {
                    end = found;
                }
            }
        }
        int members = findSectionHeaderIndex(text, contentStart, "项目组主要成员情况");
        if (members >= 0 && members < end) {
            end = members;
        }
        int budget = text.indexOf("科研项目费用预算表", contentStart);
        if (budget >= 0 && budget < end) {
            end = budget;
        }
        return end;
    }

    private static int sectionIndex(String fieldKey) {
        if (StringUtils.isBlank(fieldKey)) {
            return -1;
        }
        for (int i = 0; i < SECTIONS.size(); i++) {
            if (SECTIONS.get(i).fieldKey().equals(fieldKey)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * 识别章节标题位置：关键词后须为括号、冒号、空白或文本结束，避免误匹配正文中的短语。
     */
    private static int findSectionHeaderIndex(String text, int from, String keyword) {
        if (StringUtils.isBlank(keyword) || from >= text.length()) {
            return -1;
        }
        int searchFrom = from;
        while (searchFrom < text.length()) {
            int idx = text.indexOf(keyword, searchFrom);
            if (idx < 0) {
                return -1;
            }
            if (isSectionHeaderAt(text, idx, keyword)) {
                return idx;
            }
            searchFrom = idx + 1;
        }
        return -1;
    }

    private static boolean isSectionHeaderAt(String text, int idx, String keyword) {
        if (idx > 0) {
            char before = text.charAt(idx - 1);
            if (before != ' ' && before != '\t' && before != '：' && before != ':'
                && before != '）' && before != ')' && before != '；' && before != ';'
                && before != '。' && before != '！' && before != '!' && before != '?' && before != '？') {
                if (!Character.isWhitespace(before) && isCjk(before)) {
                    return false;
                }
            }
        }
        int after = idx + keyword.length();
        if (after >= text.length()) {
            return true;
        }
        char c = text.charAt(after);
        return c == '（' || c == '(' || c == '：' || c == ':' || Character.isWhitespace(c);
    }

    /**
     * 标签后正文起始：优先紧邻冒号；否则解析紧跟的「（说明）」括号，勿在正文中扫描远端括号。
     */
    private static int resolveContentStart(String text, int from) {
        int i = from;
        while (i < text.length() && Character.isWhitespace(text.charAt(i))) {
            i++;
        }
        if (i >= text.length()) {
            return -1;
        }
        if (text.charAt(i) == '：' || text.charAt(i) == ':') {
            return i + 1;
        }
        // 先消化紧跟的「（说明）」括号，避免 50 字窗口误吃到下一节标题后的冒号。
        if (text.charAt(i) == '（' || text.charAt(i) == '(') {
            int close = findLabelCloseParen(text, i);
            if (close > i) {
                i = close + 1;
                while (i < text.length() && Character.isWhitespace(text.charAt(i))) {
                    i++;
                }
                if (i < text.length() && (text.charAt(i) == '：' || text.charAt(i) == ':')) {
                    i++;
                }
                return i >= text.length() ? -1 : i;
            }
        }
        int earlyColon = indexColon(text, from, Math.min(from + 50, text.length()));
        if (earlyColon >= 0) {
            return earlyColon + 1;
        }
        return i;
    }

    private static int findLabelCloseParen(String text, int openIdx) {
        char open = text.charAt(openIdx);
        char closeChar = open == '（' ? '）' : ')';
        int depth = 0;
        int limit = Math.min(openIdx + 120, text.length());
        for (int j = openIdx; j < limit; j++) {
            char c = text.charAt(j);
            if (c == open) {
                depth++;
            } else if (c == closeChar) {
                depth--;
                if (depth == 0) {
                    return j;
                }
            }
        }
        return -1;
    }

    private static int indexKeywordInPrepared(String prepared, String keyword) {
        String key = RpmApplyFormOcrTextNormalizer.collapseCjkSpaces(keyword);
        int idx = prepared.indexOf(key);
        if (idx >= 0) {
            return idx;
        }
        return RpmApplyFormOcrTextNormalizer.fuzzyIndexOf(prepared, keyword);
    }

    private static int indexColon(String text, int from, int to) {
        for (int i = from; i < to; i++) {
            char c = text.charAt(i);
            if (c == '：' || c == ':') {
                return i;
            }
        }
        return -1;
    }

    private static void parseReportingUnit(String text, RpmApplyFormParseVo vo) {
        Matcher reporting = REPORTING_UNIT_WITH_DATE.matcher(text);
        if (reporting.find()) {
            vo.setReportingUnit(trimReportingUnit(reporting.group(1)));
            vo.setApplyFillDate(formatIsoDate(reporting.group(2), reporting.group(3), reporting.group(4)));
            return;
        }
        Matcher beforeProject = REPORTING_UNIT_BEFORE_PROJECT.matcher(text);
        if (beforeProject.find()) {
            vo.setReportingUnit(trimReportingUnit(beforeProject.group(1)));
            return;
        }
        Matcher budget = REPORTING_UNIT_BUDGET.matcher(text);
        if (budget.find()) {
            String unit = trimReportingUnit(budget.group(1));
            if (unit != null && unit.length() <= 80) {
                vo.setReportingUnit(unit);
            }
        }
    }

    private static String trimReportingUnit(String raw) {
        if (raw == null) {
            return null;
        }
        return StringUtils.trim(raw.replaceAll("\\s{2,}", " "));
    }

    private static void parseMembers(String text, RpmApplyFormParseVo vo, boolean ocrMode) {
        int start = ocrMode
            ? RpmApplyFormOcrTextNormalizer.fuzzyIndexOf(text, "项目组主要成员情况")
            : text.indexOf("项目组主要成员情况");
        if (start < 0) {
            return;
        }
        int end = ocrMode
            ? RpmApplyFormOcrTextNormalizer.fuzzyIndexOf(text, "科研项目费用预算表", start)
            : text.indexOf("科研项目费用预算表", start);
        if (end < 0) {
            end = ocrMode
                ? RpmApplyFormOcrTextNormalizer.fuzzyIndexOf(text, "科研项目资金概算表", start)
                : text.indexOf("科研项目资金概算表", start);
        }
        if (end < 0) {
            end = text.length();
        }
        String block = text.substring(start, end);
        List<RpmProjectMemberBo> members = RpmApplyFormMemberParser.parseMemberBlock(block);
        vo.setMemberList(RpmApplyFormParseConvert.toMemberVos(members));
        if (members.isEmpty()) {
            vo.getParseNotes().add("未解析到项目组成员行，请手工核对成员表");
        }
    }

    private static void parseReportingUnitOcr(String text, RpmApplyFormParseVo vo) {
        Matcher reporting = OCR_REPORTING_UNIT_WITH_DATE.matcher(text);
        if (reporting.find()) {
            vo.setReportingUnit(trimReportingUnit(collapseFieldValue(reporting.group(1))));
            vo.setApplyFillDate(formatIsoDate(reporting.group(2), reporting.group(3), reporting.group(4)));
            return;
        }
        Matcher beforeProject = OCR_REPORTING_UNIT_BEFORE_PROJECT.matcher(text);
        if (beforeProject.find()) {
            vo.setReportingUnit(trimReportingUnit(collapseFieldValue(beforeProject.group(1))));
            return;
        }
        parseReportingUnit(text, vo);
    }

    private static String collapseFieldValue(String raw) {
        if (raw == null) {
            return null;
        }
        return RpmApplyFormOcrTextNormalizer.collapseCjkSpaces(raw).replaceAll("\\s{2,}", " ").trim();
    }

    private static String ocrKeyword(String keyword) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < keyword.length(); i++) {
            char c = keyword.charAt(i);
            sb.append(Pattern.quote(String.valueOf(c)));
            if (isCjk(c) && i + 1 < keyword.length() && isCjk(keyword.charAt(i + 1))) {
                sb.append("\\s*");
            }
        }
        return sb.toString();
    }

    private static boolean isCjk(char c) {
        return (c >= 0x3400 && c <= 0x4dbf) || (c >= 0x4e00 && c <= 0x9fff);
    }

    public static void refreshRecognizedFields(RpmApplyFormParseVo vo) {
        fillRecognizedFields(vo);
    }

    private static void fillRecognizedFields(RpmApplyFormParseVo vo) {
        Map<String, Boolean> map = new LinkedHashMap<>();
        map.put("projectName", StringUtils.isNotBlank(vo.getProjectName()));
        map.put("reportingUnit", StringUtils.isNotBlank(vo.getReportingUnit()));
        map.put("applyFillDate", StringUtils.isNotBlank(vo.getApplyFillDate()));
        map.put("leaderName", StringUtils.isNotBlank(vo.getLeaderName()));
        map.put("planStartDate", StringUtils.isNotBlank(vo.getPlanStartDate()));
        map.put("planEndDate", StringUtils.isNotBlank(vo.getPlanEndDate()));
        map.put("totalBudgetWan", vo.getTotalBudgetWan() != null);
        map.put("appliedBudgetWan", vo.getAppliedBudgetWan() != null);
        map.put("backgroundNecessity", StringUtils.isNotBlank(vo.getBackgroundNecessity()));
        map.put("researchFoundation", StringUtils.isNotBlank(vo.getResearchFoundation()));
        map.put("progressPlan", StringUtils.isNotBlank(vo.getProgressPlan()));
        map.put("expectedTarget", StringUtils.isNotBlank(vo.getExpectedTarget()));
        map.put("researchSummary", StringUtils.isNotBlank(vo.getResearchSummary()));
        map.put("innovationPoints", StringUtils.isNotBlank(vo.getInnovationPoints()));
        map.put("technicalRoute", StringUtils.isNotBlank(vo.getTechnicalRoute()));
        map.put("expectedBenefits", StringUtils.isNotBlank(vo.getExpectedBenefits()));
        map.put("memberList", vo.getMemberList() != null && !vo.getMemberList().isEmpty());
        vo.setRecognizedFields(map);
    }

    private static String normalize(String text) {
        return text.replace('\r', ' ').replace('\n', ' ').replaceAll("\\s{2,}", " ").trim();
    }

    private static String trimSection(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        if (t.startsWith("（") || t.startsWith("(")) {
            int close = Math.max(t.indexOf('）'), t.indexOf(')'));
            if (close > 0 && close < 120) {
                t = t.substring(close + 1).trim();
            }
        }
        return t;
    }

    private static String parseChineseDate(String s) {
        Matcher m = Pattern.compile("(\\d{4})年(\\d{1,2})月(\\d{1,2})日").matcher(s);
        if (!m.find()) {
            return null;
        }
        return formatIsoDate(m.group(1), m.group(2), m.group(3));
    }

    private static String formatIsoDate(String year, String month, String day) {
        LocalDate d = LocalDate.of(Integer.parseInt(year), Integer.parseInt(month), Integer.parseInt(day));
        return d.format(DateTimeFormatter.ISO_LOCAL_DATE);
    }

    private static String yearMonthToStart(String year, String month) {
        YearMonth ym = YearMonth.of(Integer.parseInt(year), Integer.parseInt(month));
        return ym.atDay(1).format(DateTimeFormatter.ISO_LOCAL_DATE);
    }

    private static String yearMonthToEnd(String year, String month) {
        YearMonth ym = YearMonth.of(Integer.parseInt(year), Integer.parseInt(month));
        return ym.atEndOfMonth().format(DateTimeFormatter.ISO_LOCAL_DATE);
    }

    /** 万元 -> 元（与前端 BUDGET_YUAN_PER_WAN 一致） */
    public static BigDecimal wanToYuan(BigDecimal wan) {
        if (wan == null) {
            return null;
        }
        return wan.multiply(BigDecimal.valueOf(10_000)).setScale(2, RoundingMode.HALF_UP);
    }
}
