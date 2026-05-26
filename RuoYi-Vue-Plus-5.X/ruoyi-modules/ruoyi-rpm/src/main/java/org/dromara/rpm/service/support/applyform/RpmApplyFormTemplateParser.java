package org.dromara.rpm.service.support.applyform;

import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.domain.bo.RpmProjectMemberBo;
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

    private static final String TEMPLATE_NAME = "华北有色科技研发项目申报表(docx)";

    private static final Pattern REPORTING_UNIT_WITH_DATE = Pattern.compile(
        "填报单位[：:]\\s*(.+?)\\s*(\\d{4})\\s*年\\s*(\\d{1,2})\\s*月\\s*(\\d{1,2})\\s*日");
    private static final Pattern REPORTING_UNIT_BEFORE_PROJECT = Pattern.compile(
        "填报单位[：:]\\s*(.+?)\\s+项目名称");
    private static final Pattern REPORTING_UNIT_BUDGET = Pattern.compile(
        "填报单位[：:]\\s*(.+?)\\s+金额单位");
    private static final Pattern PROJECT_NAME = Pattern.compile("项目名称\\s*([^项目负责人\\s]{2,120}?)\\s*项目负责人");
    private static final Pattern LEADER_NAME = Pattern.compile("项目负责人\\s*([^项目总经费\\s]{2,20})\\s*项目总经费");
    private static final Pattern TOTAL_BUDGET_WAN = Pattern.compile("项目总经费[（(]万元[）)]\\s*([\\d.]+)?\\s*申请经费");
    private static final Pattern APPLIED_BUDGET_WAN = Pattern.compile("申请经费[（(]万元[）)]\\s*([\\d.]+)?\\s*计划起止时间");
    private static final Pattern PLAN_PERIOD = Pattern.compile("计划起止时间\\s*(\\d{4})\\.(\\d{1,2})\\s*[-—~至到]+\\s*(\\d{4})\\.(\\d{1,2})");

    private static final Pattern OCR_REPORTING_UNIT_WITH_DATE = Pattern.compile(
        ocrKeyword("填报单位") + "[：:]\\s*(.+?)\\s*(\\d{4})\\s*年\\s*(\\d{1,2})\\s*月\\s*(\\d{1,2})\\s*日");
    private static final Pattern OCR_REPORTING_UNIT_BEFORE_PROJECT = Pattern.compile(
        ocrKeyword("填报单位") + "[：:]\\s*(.+?)\\s+" + ocrKeyword("项目名称"));
    private static final Pattern OCR_PROJECT_NAME = Pattern.compile(
        ocrKeyword("项目名称") + "\\s*([^项目负责人\\s]{2,120}?)\\s*" + ocrKeyword("项目负责人"));
    private static final Pattern OCR_LEADER_NAME = Pattern.compile(
        ocrKeyword("项目负责人") + "\\s*([^项目总经费\\s]{2,20})\\s*" + ocrKeyword("项目总经费"));
    private static final Pattern OCR_TOTAL_BUDGET_WAN = Pattern.compile(
        ocrKeyword("项目总经费") + "[（(]万元[）)]\\s*([\\d.]+)?\\s*" + ocrKeyword("申请经费"));
    private static final Pattern OCR_APPLIED_BUDGET_WAN = Pattern.compile(
        ocrKeyword("申请经费") + "[（(]万元[）)]\\s*([\\d.]+)?\\s*" + ocrKeyword("计划起止时间"));
    private static final Pattern OCR_PLAN_PERIOD = Pattern.compile(
        ocrKeyword("计划起止时间") + "\\s*(\\d{4})\\.(\\d{1,2})\\s*[-—~至到]+\\s*(\\d{4})\\.(\\d{1,2})");

    private record SectionRule(String fieldKey, String startKeyword, String endKeyword) {
    }

    private static final List<SectionRule> SECTIONS = List.of(
        new SectionRule("backgroundNecessity", "项目研究的主要目的、意义和必要性", "项目研究工作基础及条件"),
        new SectionRule("researchFoundation", "项目研究工作基础及条件", "项目进度安排"),
        new SectionRule("progressPlan", "项目进度安排", "研究目标"),
        new SectionRule("expectedTarget", "研究目标", "主要研究开发内容"),
        new SectionRule("researchSummary", "主要研究开发内容", "项目创新点及拟解决的关键技术问题"),
        new SectionRule("innovationPoints", "项目创新点及拟解决的关键技术问题", "研究方法和工艺技术路线"),
        new SectionRule("technicalRoute", "研究方法和工艺技术路线", "预期的经济、社会效益分析及成果应用、产业化衔接情况"),
        new SectionRule("expectedBenefits", "预期的经济、社会效益分析及成果应用、产业化衔接情况", "项目组主要成员情况")
    );

    private RpmApplyFormTemplateParser() {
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
        vo.setTemplateName(TEMPLATE_NAME);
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
                ? extractSectionOcr(text, rule.startKeyword(), rule.endKeyword())
                : extractSection(text, rule.startKeyword(), rule.endKeyword());
            applySection(vo, rule.fieldKey(), content);
        }

        if (tableMembers != null && !tableMembers.isEmpty()) {
            vo.setMemberList(tableMembers);
        } else {
            parseMembers(text, vo, ocrMode);
        }
        if (ocrMode) {
            applyOcrFallbackFields(text, vo);
        }
        fillRecognizedFields(vo);
        if (vo.getRecognizedFields().values().stream().noneMatch(Boolean::booleanValue)) {
            vo.getParseNotes().add(ocrMode
                ? "OCR 未匹配到已知模板字段，请人工核对或改传 docx"
                : "未匹配到已知模板字段，请确认附件为华北有色 docx 申报表样表");
        }
        return vo;
    }

    private static final Pattern BARE_PLAN_PERIOD = Pattern.compile(
        "(\\d{4})\\.(\\d{1,2})\\s*[-—~至到]+\\s*(\\d{4})\\.(\\d{1,2})");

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

    private static String extractSection(String text, String startKeyword, String endKeyword) {
        int idx = text.indexOf(startKeyword);
        if (idx < 0) {
            return null;
        }
        return extractSectionFromIndex(text, idx, startKeyword.length(), endKeyword);
    }

    private static String extractSectionOcr(String text, String startKeyword, String endKeyword) {
        int idx = RpmApplyFormOcrTextNormalizer.fuzzyIndexOf(text, startKeyword);
        if (idx < 0) {
            return null;
        }
        return extractSectionFromIndex(text, idx, startKeyword.length(), endKeyword);
    }

    private static String extractSectionFromIndex(String text, int idx, int keywordLen, String endKeyword) {
        int colon = indexColon(text, idx + keywordLen, Math.min(idx + keywordLen + 160, text.length()));
        if (colon < 0) {
            return null;
        }
        int contentStart = colon + 1;
        int end = StringUtils.isNotBlank(endKeyword)
            ? RpmApplyFormOcrTextNormalizer.fuzzyIndexOf(text, endKeyword, contentStart)
            : text.length();
        if (end < 0) {
            end = text.length();
        }
        return trimSection(text.substring(contentStart, end));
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
        vo.setMemberList(members);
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
