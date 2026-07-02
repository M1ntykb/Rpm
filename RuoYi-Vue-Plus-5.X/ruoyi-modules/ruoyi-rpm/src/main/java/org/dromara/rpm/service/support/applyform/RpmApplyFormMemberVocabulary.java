package org.dromara.rpm.service.support.applyform;

import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.config.RpmApplyFormOcrProperties;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 申报表成员表解析词表（项目角色 / 学历 / 职称 / 职务）。
 * <p>
 * 默认可覆盖「华北有色科技研发项目申报表」样表；可通过 {@code rpm.apply-form.*} 扩展，
 * 以支持同版式附件中不同人员、不同角色措辞，而非写死某一联调项目的人名。
 */
public final class RpmApplyFormMemberVocabulary {

    public static final int NAME_MIN_LEN = 2;
    public static final int NAME_MAX_LEN = 12;

    private static volatile RpmApplyFormMemberVocabulary active = defaults();

    private final List<String> projectRoles;
    private final List<String> educations;
    private final List<String> titles;
    private final List<String> positions;
    private final Pattern memberSegment;
    private final Pattern memberHead;
    private final Pattern pdfMemberRow;
    private final Pattern ocrMemberRow;
    private final Pattern memberLineHead;
    private final Pattern memberLineInText;
    private final Pattern ocrMemberLineHead;
    private final Pattern ocrMemberLineInText;
    private final Pattern memberBufferHead;
    private final Pattern ocrMemberBufferHead;
    private final Pattern validMemberName;

    private RpmApplyFormMemberVocabulary(
        List<String> projectRoles,
        List<String> educations,
        List<String> titles,
        List<String> positions
    ) {
        this.projectRoles = List.copyOf(projectRoles);
        this.educations = List.copyOf(educations);
        this.titles = List.copyOf(titles);
        this.positions = List.copyOf(positions);
        String roleGroup = joinAlternation(this.projectRoles);
        String eduGroup = joinAlternation(this.educations);
        String nameGroup = "[\\u4e00-\\u9fa5·A-Za-z]{" + NAME_MIN_LEN + "," + NAME_MAX_LEN + "}";
        this.validMemberName = Pattern.compile("^" + nameGroup + "$");
        String genderGroup = "[男女]";
        String looseGenderGroup = "(?:[男女]|囗|口|〇|O|0|o|Q|q|I|l|1|\\|)";
        this.memberLineHead = Pattern.compile(
            "^(" + nameGroup + ")\\s+" + genderGroup + "\\s+(\\d{1,2})\\b");
        this.memberLineInText = Pattern.compile(
            "(?<!\\S)(" + nameGroup + ")\\s+" + genderGroup + "\\s+(\\d{1,2})\\b");
        this.ocrMemberLineHead = Pattern.compile(
            "^(" + nameGroup + ")\\s*(?:" + looseGenderGroup + "\\s*)?(\\d{1,2})\\b");
        this.ocrMemberLineInText = Pattern.compile(
            "(?<!\\S)(" + nameGroup + ")\\s*(?:" + looseGenderGroup + "\\s*)?(\\d{1,2})\\b");
        this.memberBufferHead = Pattern.compile(
            "^(" + nameGroup + ")\\s+(" + genderGroup + ")\\s+(\\d{1,2})\\s+(.*)$");
        this.ocrMemberBufferHead = Pattern.compile(
            "^(" + nameGroup + ")\\s*(?:" + looseGenderGroup + "\\s*)?(\\d{1,2})\\s+(.*)$");
        this.memberSegment = Pattern.compile(
            "(" + nameGroup + ")([男女])(\\d{1,2})(" + eduGroup + ")(.+?)(" + roleGroup + ")");
        this.memberHead = Pattern.compile(
            "^(" + nameGroup + ")([男女])(\\d{1,2})(" + eduGroup + ")(.*)$");
        this.pdfMemberRow = Pattern.compile(
            "(" + nameGroup + ")\\s+([男女])\\s+(\\d{1,2})\\s+(.*?)(" + roleGroup + ")");
        this.ocrMemberRow = Pattern.compile(
            "(" + nameGroup + ")\\s*(?:([男女])\\s*)?(\\d{1,2})\\s+(.*?)(" + roleGroup + ")");
    }

    public static RpmApplyFormMemberVocabulary active() {
        return active;
    }

    public static void install(RpmApplyFormMemberVocabulary vocabulary) {
        active = vocabulary == null ? defaults() : vocabulary;
    }

    public static RpmApplyFormMemberVocabulary defaults() {
        return new RpmApplyFormMemberVocabulary(
            defaultProjectRoles(),
            defaultEducations(),
            defaultTitles(),
            defaultPositions()
        );
    }

    public static RpmApplyFormMemberVocabulary fromProperties(RpmApplyFormOcrProperties properties) {
        if (properties == null) {
            return defaults();
        }
        return new RpmApplyFormMemberVocabulary(
            mergeList(defaultProjectRoles(), properties.getMemberProjectRoles()),
            mergeList(defaultEducations(), properties.getMemberEducations()),
            mergeList(defaultTitles(), properties.getMemberTitles()),
            mergeList(defaultPositions(), properties.getMemberPositions())
        );
    }

    /** 测试或脚本用：完全指定词表 */
    public static RpmApplyFormMemberVocabulary custom(
        List<String> projectRoles,
        List<String> educations,
        List<String> titles,
        List<String> positions
    ) {
        return new RpmApplyFormMemberVocabulary(
            mergeList(defaultProjectRoles(), projectRoles),
            mergeList(defaultEducations(), educations),
            mergeList(defaultTitles(), titles),
            mergeList(defaultPositions(), positions)
        );
    }

    public List<String> projectRoles() {
        return projectRoles;
    }

    public List<String> educations() {
        return educations;
    }

    public List<String> titles() {
        return titles;
    }

    public List<String> positions() {
        return positions;
    }

    public Pattern memberSegment() {
        return memberSegment;
    }

    public Pattern memberHead() {
        return memberHead;
    }

    public Pattern pdfMemberRow() {
        return pdfMemberRow;
    }

    public Pattern ocrMemberRow() {
        return ocrMemberRow;
    }

    public Pattern memberLineHead() {
        return memberLineHead;
    }

    public Pattern memberLineInText() {
        return memberLineInText;
    }

    public Pattern ocrMemberLineHead() {
        return ocrMemberLineHead;
    }

    public Pattern ocrMemberLineInText() {
        return ocrMemberLineInText;
    }

    public Pattern memberBufferHead() {
        return memberBufferHead;
    }

    public Pattern ocrMemberBufferHead() {
        return ocrMemberBufferHead;
    }

    public Pattern validMemberName() {
        return validMemberName;
    }

    public Pattern pdfMemberLinePattern() {
        String eduGroup = joinAlternation(educations);
        String roleGroup = joinAlternation(projectRoles);
        String nameGroup = "[\\u4e00-\\u9fa5·A-Za-z]{" + NAME_MIN_LEN + "," + NAME_MAX_LEN + "}";
        return Pattern.compile(
            "^(" + nameGroup + ")\\s+([男女])\\s+(\\d{1,2})\\s+"
                + "(" + eduGroup + ")\\s+(.+?)\\s+"
                + "(" + roleGroup + ")$");
    }

    private static List<String> defaultProjectRoles() {
        return List.of(
            "项目总负责", "项目负责人", "项目副负责", "项目负责", "技术顾问", "综合研究"
        );
    }

    private static List<String> defaultEducations() {
        return List.of("博士研究生", "硕士研究生", "职高/中专", "本科", "专科", "高中");
    }

    private static List<String> defaultTitles() {
        return List.of(
            "正高级工程师", "高级工程师", "中级工程师", "助理研究员", "研究员", "技术员", "经济师", "工程师"
        );
    }

    private static List<String> defaultPositions() {
        return List.of("主任工程师", "主任助理");
    }

    private static List<String> mergeList(List<String> defaults, List<String> overrides) {
        if (overrides == null || overrides.isEmpty()) {
            return defaults;
        }
        LinkedHashSet<String> merged = new LinkedHashSet<>(defaults);
        for (String item : overrides) {
            if (StringUtils.isNotBlank(item)) {
                merged.add(StringUtils.trim(item));
            }
        }
        return new ArrayList<>(merged);
    }

    private static String joinAlternation(List<String> items) {
        return items.stream()
            .filter(StringUtils::isNotBlank)
            .sorted(Comparator.comparingInt(String::length).reversed())
            .map(Pattern::quote)
            .collect(Collectors.joining("|"));
    }
}
