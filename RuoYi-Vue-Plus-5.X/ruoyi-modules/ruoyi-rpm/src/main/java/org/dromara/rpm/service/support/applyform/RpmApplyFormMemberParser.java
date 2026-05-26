package org.dromara.rpm.service.support.applyform;

import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.domain.bo.RpmProjectMemberBo;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 华北有色申报表 · 项目组成员表解析（姓名 / 职称 / 职务 / 在项目中作用 分列）。
 */
final class RpmApplyFormMemberParser {

    private static final Pattern MEMBER_SEGMENT = Pattern.compile(
        "([\\u4e00-\\u9fa5·A-Za-z]{2,12})([男女])(\\d{1,2})"
            + "(博士研究生|硕士研究生|本科|专科|高中|职高/中专)"
            + "(.+?)"
            + "(项目总负责|项目副负责|技术顾问|综合研究)"
    );

    private static final Pattern MEMBER_HEAD = Pattern.compile(
        "^([\\u4e00-\\u9fa5·A-Za-z]{2,12})([男女])(\\d{1,2})(博士研究生|硕士研究生|本科|专科|高中|职高/中专)(.*)$"
    );

    /** 在项目中作用（OCR/PDF 常写「项目负责人」「项目负责」） */
    private static final String ROLE_SUFFIX_GROUP = "项目总负责|项目负责人|项目副负责|项目负责|技术顾问|综合研究";

    private static final List<String> PROJECT_ROLES = List.of(
        "项目总负责", "项目负责人", "项目副负责", "项目负责", "技术顾问", "综合研究"
    );

    private static final Pattern PDF_MEMBER_ROW = Pattern.compile(
        "([\\u4e00-\\u9fa5·A-Za-z]{2,12})\\s+([男女])\\s+(\\d{1,2})\\s+(.*?)(?:" + ROLE_SUFFIX_GROUP + ")"
    );

    /** OCR 成员行：性别可有可无，姓名限中文 2–4 字以过滤噪声 */
    private static final Pattern OCR_MEMBER_ROW = Pattern.compile(
        "([\\u4e00-\\u9fa5·]{2,4})\\s*(?:([男女])\\s*)?(\\d{1,2})\\s+(.*?)(?:" + ROLE_SUFFIX_GROUP + ")"
    );

    private static final Pattern VALID_OCR_NAME = Pattern.compile("^[\\u4e00-\\u9fa5·]{2,4}$");

    private static final Pattern VALID_MEMBER_NAME = Pattern.compile("^[\\u4e00-\\u9fa5·A-Za-z]{2,12}$");

    /** 成员行首：姓名 + 性别 + 年龄（用于 PDF/OCR 多行碎片聚类） */
    private static final Pattern MEMBER_LINE_HEAD = Pattern.compile(
        "^([\\u4e00-\\u9fa5·A-Za-z]{2,12})\\s+([男女])\\s+(\\d{1,2})\\b");

    private static final Pattern MEMBER_BUFFER_HEAD = Pattern.compile(
        "^([\\u4e00-\\u9fa5·A-Za-z]{2,12})\\s+([男女])\\s+(\\d{1,2})\\s+(.*)$");

    private static final List<String> EDUCATIONS = List.of(
        "博士研究生", "硕士研究生", "职高/中专", "本科", "专科", "高中"
    );

    /** 职务（行尾、职称之前；不含「工程师/技术员」以免与职称混淆） */
    private static final List<String> POSITIONS = List.of(
        "主任工程师", "主任助理"
    );

    /** 职称（行尾，最长优先） */
    private static final List<String> TITLES = List.of(
        "正高级工程师", "高级工程师", "中级工程师", "助理研究员", "研究员", "技术员", "经济师", "工程师"
    );

    private RpmApplyFormMemberParser() {
    }

    static List<RpmProjectMemberBo> parseMemberBlock(String block) {
        if (StringUtils.isBlank(block)) {
            return List.of();
        }
        List<RpmProjectMemberBo> pdfLines = parsePdfMemberBlock(block);
        if (!pdfLines.isEmpty()) {
            return pdfLines;
        }
        return parseSegmentMembers(block);
    }

    /**
     * OCR / 扫描 PDF 成员表：多策略解析并合并，避免单行正则仅命中部分成员（如 4/8 人）。
     */
    static List<RpmProjectMemberBo> parseOcrMemberBlock(String block) {
        if (StringUtils.isBlank(block)) {
            return List.of();
        }
        String flat = memberFlatText(block, true);
        return bestMemberParse(
            parseFragmentedMemberBlock(block),
            parsePdfMemberFlat(flat),
            parsePdfMemberByLines(block),
            parseOcrMemberFlat(flat),
            parseOcrMemberLines(block),
            parseSegmentMembers(block),
            parseMembersByHeadAnchors(block)
        );
    }

    /**
     * 合并多路成员解析结果：按姓名去重，保留字段更完整的一条。
     */
    static List<RpmProjectMemberBo> mergeMemberResults(List<RpmProjectMemberBo> first, List<RpmProjectMemberBo> second) {
        Map<String, RpmProjectMemberBo> byName = new LinkedHashMap<>();
        mergeInto(byName, first);
        mergeInto(byName, second);
        return new ArrayList<>(byName.values());
    }

    @SafeVarargs
    private static List<RpmProjectMemberBo> mergeMemberResults(List<RpmProjectMemberBo>... lists) {
        Map<String, RpmProjectMemberBo> byName = new LinkedHashMap<>();
        if (lists != null) {
            for (List<RpmProjectMemberBo> list : lists) {
                mergeInto(byName, list);
            }
        }
        return new ArrayList<>(byName.values());
    }

    private static void mergeInto(Map<String, RpmProjectMemberBo> byName, List<RpmProjectMemberBo> list) {
        if (list == null) {
            return;
        }
        for (RpmProjectMemberBo row : list) {
            if (row == null || StringUtils.isBlank(row.getName())) {
                continue;
            }
            String name = StringUtils.trim(row.getName());
            RpmProjectMemberBo existing = byName.get(name);
            if (existing == null || memberCompleteness(row) > memberCompleteness(existing)) {
                byName.put(name, row);
            }
        }
    }

    private static int memberCompleteness(RpmProjectMemberBo row) {
        int score = 0;
        if (StringUtils.isNotBlank(row.getEducation())) {
            score += 3;
        }
        if (StringUtils.isNotBlank(row.getMajor())) {
            score += 3;
        }
        if (StringUtils.isNotBlank(row.getTitle())) {
            score += 2;
        }
        if (StringUtils.isNotBlank(row.getPosition())) {
            score += 2;
        }
        if (StringUtils.isNotBlank(row.getProjectRole())) {
            score += 2;
        }
        if (row.getAge() != null) {
            score += 1;
        }
        return score;
    }

    @SafeVarargs
    private static List<RpmProjectMemberBo> bestMemberParse(List<RpmProjectMemberBo>... candidates) {
        List<RpmProjectMemberBo> merged = mergeMemberResults(candidates);
        int bestSingle = 0;
        for (List<RpmProjectMemberBo> list : candidates) {
            if (list != null && list.size() > bestSingle) {
                bestSingle = list.size();
            }
        }
        if (merged.size() >= bestSingle) {
            return merged;
        }
        for (List<RpmProjectMemberBo> list : candidates) {
            if (list != null && list.size() == bestSingle) {
                return mergeMemberResults(list, merged);
            }
        }
        return merged;
    }

    /**
     * PDFBox 多行换行 + 学历/专业碎片：按「姓名 性别 年龄」行首聚类后逐人解析。
     */
    static List<RpmProjectMemberBo> parseFragmentedMemberBlock(String block) {
        if (StringUtils.isBlank(block)) {
            return List.of();
        }
        List<String> buffers = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        StringBuilder pendingPrefix = new StringBuilder();
        for (String rawLine : block.split("\\R")) {
            String line = RpmApplyFormOcrTextNormalizer.prepareRaw(rawLine).replaceAll("\\s{2,}", " ").trim();
            if (StringUtils.isBlank(line) || isMemberHeaderLine(line) || isMemberNoiseLine(line)) {
                continue;
            }
            if (MEMBER_LINE_HEAD.matcher(line).find()) {
                if (current.length() > 0) {
                    buffers.add(current.toString());
                }
                current = new StringBuilder();
                if (pendingPrefix.length() > 0) {
                    current.append(pendingPrefix).append(' ');
                    pendingPrefix.setLength(0);
                }
                current.append(line);
            } else if (current.length() > 0 && memberBufferHasRole(current.toString())) {
                if (pendingPrefix.length() > 0) {
                    pendingPrefix.append(' ');
                }
                pendingPrefix.append(line);
            } else if (current.length() > 0) {
                current.append(' ').append(line);
            } else if (pendingPrefix.length() > 0) {
                pendingPrefix.append(' ').append(line);
            } else {
                pendingPrefix.append(line);
            }
        }
        if (current.length() > 0) {
            buffers.add(current.toString());
        }
        List<RpmProjectMemberBo> members = new ArrayList<>();
        for (String buf : buffers) {
            RpmProjectMemberBo row = parseMemberBuffer(buf);
            if (row != null && StringUtils.isNotBlank(row.getName())) {
                members.add(row);
            }
        }
        return members;
    }

    /**
     * 仅按「姓名 性别 年龄」行首切分，角色可从片段中推断或默认「综合研究」。
     */
    static List<RpmProjectMemberBo> parseMembersByHeadAnchors(String block) {
        if (StringUtils.isBlank(block)) {
            return List.of();
        }
        List<String> buffers = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        StringBuilder pendingPrefix = new StringBuilder();
        for (String rawLine : block.split("\\R")) {
            String line = RpmApplyFormOcrTextNormalizer.prepareRaw(rawLine).replaceAll("\\s{2,}", " ").trim();
            if (StringUtils.isBlank(line) || isMemberHeaderLine(line) || isMemberNoiseLine(line)) {
                continue;
            }
            if (MEMBER_LINE_HEAD.matcher(line).find()) {
                if (current.length() > 0) {
                    buffers.add(current.toString());
                }
                current = new StringBuilder();
                if (pendingPrefix.length() > 0) {
                    current.append(pendingPrefix).append(' ');
                    pendingPrefix.setLength(0);
                }
                current.append(line);
            } else if (current.length() > 0 && memberBufferHasRole(current.toString())) {
                if (pendingPrefix.length() > 0) {
                    pendingPrefix.append(' ');
                }
                pendingPrefix.append(line);
            } else if (current.length() > 0) {
                current.append(' ').append(line);
            } else if (pendingPrefix.length() > 0) {
                pendingPrefix.append(' ').append(line);
            } else {
                pendingPrefix.append(line);
            }
        }
        if (current.length() > 0) {
            buffers.add(current.toString());
        }
        List<RpmProjectMemberBo> members = new ArrayList<>();
        for (String buf : buffers) {
            RpmProjectMemberBo row = parseMemberBufferRelaxed(buf);
            if (row != null && StringUtils.isNotBlank(row.getName())) {
                members.add(row);
            }
        }
        return members;
    }

    private static boolean memberBufferHasRole(String buffer) {
        return inferRoleFromText(buffer) != null;
    }

    private static String inferRoleFromText(String text) {
        if (StringUtils.isBlank(text)) {
            return null;
        }
        String flat = text.replaceAll("\\R+", " ").replaceAll("\\s{2,}", " ").trim();
        for (String role : PROJECT_ROLES.stream().sorted(Comparator.comparingInt(String::length).reversed()).toList()) {
            if (flat.contains(role)) {
                return role;
            }
        }
        return null;
    }

    private static RpmProjectMemberBo parseMemberBuffer(String buffer) {
        return parseMemberBufferRelaxed(buffer);
    }

    private static RpmProjectMemberBo parseMemberBufferRelaxed(String buffer) {
        if (StringUtils.isBlank(buffer)) {
            return null;
        }
        String flat = RpmApplyFormOcrTextNormalizer.prepareRaw(buffer)
            .replaceAll("\\R+", " ")
            .replaceAll("\\s{2,}", " ")
            .trim();
        RpmProjectMemberBo row = parseOcrMemberLine(flat);
        if (row != null) {
            return row;
        }
        row = parsePdfMemberLine(flat);
        if (row != null) {
            return row;
        }
        row = parseOneSegment(flat.replace(" ", ""));
        if (row != null) {
            return row;
        }
        Matcher head = MEMBER_BUFFER_HEAD.matcher(flat);
        if (!head.matches()) {
            return null;
        }
        String name = StringUtils.trim(head.group(1));
        if (!VALID_MEMBER_NAME.matcher(name).matches()) {
            return null;
        }
        String tail = StringUtils.trim(head.group(4));
        String role = popSuffix(tail, PROJECT_ROLES);
        if (role == null) {
            role = inferRoleFromText(flat);
        }
        if (role == null) {
            role = "综合研究";
        }
        role = normalizeProjectRole(role);
        String body = tail;
        if (tail.endsWith(role)) {
            body = tail.substring(0, tail.length() - role.length()).trim();
        } else if (tail.contains(role)) {
            body = tail.replace(role, " ").replaceAll("\\s{2,}", " ").trim();
        }
        return buildPdfMemberRow(name, head.group(2), Integer.parseInt(head.group(3)), body, role);
    }

    private static String memberFlatText(String block, boolean ocrPrepare) {
        String stripped = stripMemberHeader(block);
        String flat = ocrPrepare
            ? RpmApplyFormOcrTextNormalizer.prepareRaw(stripped)
            : RpmApplyFormOcrTextNormalizer.collapseCjkSpaces(stripped);
        flat = flat.replaceAll("\\R+", " ").replaceAll("\\s{2,}", " ").trim();
        int budgetIdx = indexOfAny(flat, "科研项目费用预算表", "科研项目资金概算表", "科研项目管理系统");
        if (budgetIdx > 0) {
            flat = flat.substring(0, budgetIdx).trim();
        }
        return flat;
    }

    private static List<RpmProjectMemberBo> parseSegmentMembers(String block) {
        String data = stripMemberHeader(block);
        int budgetIdx = indexOfAny(data, "科研项目费用预算表", "科研项目资金概算表");
        if (budgetIdx > 0) {
            data = data.substring(0, budgetIdx);
        }
        data = data.replaceAll("科研项目管理系统+", " ");
        Matcher m = MEMBER_SEGMENT.matcher(data);
        List<RpmProjectMemberBo> members = new ArrayList<>();
        while (m.find()) {
            RpmProjectMemberBo row = parseOneSegment(m.group(0));
            if (row != null && StringUtils.isNotBlank(row.getName())) {
                members.add(row);
            }
        }
        return members;
    }

    private static List<RpmProjectMemberBo> parseOcrMemberLines(String block) {
        List<RpmProjectMemberBo> members = new ArrayList<>();
        for (String rawLine : block.split("\\R")) {
            String line = RpmApplyFormOcrTextNormalizer.prepareRaw(rawLine)
                .replaceAll("\\s{2,}", " ").trim();
            if (StringUtils.isBlank(line) || isMemberHeaderLine(line) || isMemberNoiseLine(line)) {
                continue;
            }
            RpmProjectMemberBo row = parseOcrMemberLine(line);
            if (row != null && StringUtils.isNotBlank(row.getName())) {
                members.add(row);
            }
        }
        return members;
    }

    private static RpmProjectMemberBo parseOcrMemberLine(String line) {
        Matcher m = OCR_MEMBER_ROW.matcher(line);
        if (!m.find()) {
            return null;
        }
        String name = StringUtils.trim(m.group(1));
        if (!VALID_OCR_NAME.matcher(name).matches()) {
            return null;
        }
        String gender = m.group(2) != null ? m.group(2) : "男";
        return buildPdfMemberRow(name, gender, Integer.parseInt(m.group(3)), m.group(4),
            normalizeProjectRole(m.group(5)));
    }

    static List<RpmProjectMemberBo> parsePdfMemberBlock(String block) {
        if (StringUtils.isBlank(block)) {
            return List.of();
        }
        String flat = memberFlatText(block, false);
        return bestMemberParse(
            parseFragmentedMemberBlock(block),
            parsePdfMemberFlat(flat),
            parsePdfMemberByLines(block),
            parseSegmentMembers(block)
        );
    }

    private static List<RpmProjectMemberBo> parsePdfMemberByLines(String block) {
        List<RpmProjectMemberBo> members = new ArrayList<>();
        for (String rawLine : block.split("\\R")) {
            String line = StringUtils.trim(rawLine).replaceAll("\\s{2,}", " ");
            if (StringUtils.isBlank(line) || isMemberHeaderLine(line) || isMemberNoiseLine(line)) {
                continue;
            }
            RpmProjectMemberBo row = parsePdfMemberLine(line);
            if (row == null) {
                row = parseOneSegment(line.replace(" ", ""));
            }
            if (row != null && StringUtils.isNotBlank(row.getName())) {
                members.add(row);
            }
        }
        return members;
    }

    private static List<RpmProjectMemberBo> parseOcrMemberFlat(String flat) {
        Matcher m = OCR_MEMBER_ROW.matcher(flat);
        List<RpmProjectMemberBo> members = new ArrayList<>();
        while (m.find()) {
            String name = StringUtils.trim(m.group(1));
            if (!VALID_OCR_NAME.matcher(name).matches()) {
                continue;
            }
            String gender = m.group(2);
            int age = Integer.parseInt(m.group(3));
            String body = m.group(4);
            String role = normalizeProjectRole(m.group(5));
            RpmProjectMemberBo row = buildPdfMemberRow(name, gender != null ? gender : "男", age, body, role);
            if (row != null && StringUtils.isNotBlank(row.getName())) {
                members.add(row);
            }
        }
        return members;
    }

    private static List<RpmProjectMemberBo> parsePdfMemberFlat(String flat) {
        Matcher m = PDF_MEMBER_ROW.matcher(flat);
        List<RpmProjectMemberBo> members = new ArrayList<>();
        int prevEnd = 0;
        List<int[]> anchors = new ArrayList<>();
        while (m.find()) {
            anchors.add(new int[] { m.start(), m.end() });
        }
        m.reset();
        int idx = 0;
        while (m.find()) {
            String prefix = flat.substring(prevEnd, m.start()).trim();
            int nextStart = (idx + 1 < anchors.size()) ? anchors.get(idx + 1)[0] : flat.length();
            String suffix = trimSuffixBeforeNextMember(flat.substring(m.end(), nextStart));
            String body = (prefix + " " + m.group(4) + " " + suffix).trim();
            RpmProjectMemberBo row = buildPdfMemberRow(
                m.group(1), m.group(2), Integer.parseInt(m.group(3)), body, normalizeProjectRole(m.group(5)));
            if (row != null && StringUtils.isNotBlank(row.getName())) {
                members.add(row);
            }
            prevEnd = m.end();
            idx++;
        }
        return members;
    }

    private static RpmProjectMemberBo buildPdfMemberRow(
        String name, String gender, int age, String body, String projectRole) {
        RpmProjectMemberBo row = new RpmProjectMemberBo();
        row.setName(StringUtils.trim(name));
        row.setGender(gender);
        row.setAge(age);
        row.setProjectRole(projectRole);
        String education = findEducationToken(body);
        row.setEducation(education);
        String rest = body;
        if (education != null) {
            rest = removeEducationFragment(rest, education);
        }
        TailParse parsed = parseMajorTitlePosition(StringUtils.trim(rest));
        row.setMajor(parsed.major());
        row.setTitle(parsed.title());
        row.setPosition(parsed.position());
        return row;
    }

    private static String trimSuffixBeforeNextMember(String suffix) {
        if (StringUtils.isBlank(suffix)) {
            return "";
        }
        Matcher next = PDF_MEMBER_ROW.matcher(suffix);
        if (next.find()) {
            return suffix.substring(0, next.start()).trim();
        }
        return suffix.trim();
    }

    private static String normalizeProjectRole(String role) {
        if ("项目负责".equals(role) || "项目负责人".equals(role)) {
            return "项目总负责";
        }
        return role;
    }

    private static String findEducationToken(String text) {
        if (StringUtils.isBlank(text)) {
            return null;
        }
        String compact = text.replace(" ", "");
        for (String edu : EDUCATIONS) {
            if (compact.contains(edu.replace(" ", ""))) {
                return edu;
            }
        }
        if (compact.contains("硕士研") && compact.contains("究生")) {
            return "硕士研究生";
        }
        if (compact.contains("博士研") && compact.contains("究生")) {
            return "博士研究生";
        }
        return null;
    }

    private static String removeEducationFragment(String text, String education) {
        String result = text;
        if (education != null && result.contains(education)) {
            result = result.replace(education, " ");
        }
        result = result.replaceAll("硕士研\\s*究生", " ");
        result = result.replaceAll("博士研\\s*究生", " ");
        result = result.replaceAll("硕士研", " ");
        result = result.replaceAll("博士研", " ");
        result = result.replaceAll("究生", " ");
        return result.replaceAll("\\s{2,}", " ").trim();
    }

    private static boolean isMemberNoiseLine(String line) {
        if (StringUtils.isBlank(line)) {
            return true;
        }
        if (line.matches("^\\d+$")) {
            return true;
        }
        return line.contains("在本项目中所") || line.contains("起的主要作用")
            || line.contains("一般项目人数");
    }

    private static boolean isMemberHeaderLine(String line) {
        return line.contains("姓名") && line.contains("性别") && line.contains("学历");
    }

    private static RpmProjectMemberBo parsePdfMemberLine(String line) {
        Pattern linePattern = Pattern.compile(
            "^([\\u4e00-\\u9fa5·A-Za-z]{2,12})\\s+([男女])\\s+(\\d{1,2})\\s+"
                + "(博士研究生|硕士研究生|本科|专科|高中|职高/中专)\\s+(.+?)\\s+"
                + "(?:" + ROLE_SUFFIX_GROUP + ")$");
        Matcher m = linePattern.matcher(line);
        if (!m.matches()) {
            return null;
        }
        RpmProjectMemberBo row = new RpmProjectMemberBo();
        row.setName(StringUtils.trim(m.group(1)));
        row.setGender(m.group(2));
        row.setAge(Integer.parseInt(m.group(3)));
        row.setEducation(StringUtils.trim(m.group(4)));
        String role = m.group(6);
        row.setProjectRole(role);
        TailParse parsed = parseMajorTitlePosition(StringUtils.trim(m.group(5)));
        row.setMajor(parsed.major());
        row.setTitle(parsed.title());
        row.setPosition(parsed.position());
        return row;
    }

    private static String stripMemberHeader(String block) {
        String s = block;
        int roleHeader = s.indexOf("在本项目中所起的主要作用");
        if (roleHeader >= 0) {
            s = s.substring(roleHeader + "在本项目中所起的主要作用".length());
        }
        s = s.replaceFirst("^姓名性别年龄学历专业职称职务", "");
        return s.trim();
    }

    private static RpmProjectMemberBo parseOneSegment(String segment) {
        Matcher head = MEMBER_HEAD.matcher(segment.trim());
        if (!head.matches()) {
            return null;
        }
        RpmProjectMemberBo row = new RpmProjectMemberBo();
        row.setName(StringUtils.trim(head.group(1)));
        row.setGender(head.group(2));
        row.setAge(Integer.parseInt(head.group(3)));
        row.setEducation(StringUtils.trim(head.group(4)));

        String tail = StringUtils.trim(head.group(5));
        String role = popSuffix(tail, PROJECT_ROLES);
        if (role == null) {
            return null;
        }
        row.setProjectRole(role);
        String body = tail.substring(0, tail.length() - role.length());

        TailParse parsed = parseMajorTitlePosition(body);
        row.setMajor(parsed.major());
        row.setTitle(parsed.title());
        row.setPosition(parsed.position());
        return row;
    }

    /**
     * 从「专业+职称+职务」混合尾串中反向解析：职务 → 职称 → 专业。
     * 华北有色样表在职称列为空时，常把「技术员」填在职务列，需与职称列区分。
     */
    private static TailParse parseMajorTitlePosition(String body) {
        String rest = StringUtils.trim(body);
        String position = null;

        for (String pos : POSITIONS) {
            if (rest.endsWith(pos)) {
                position = pos;
                rest = rest.substring(0, rest.length() - pos.length());
                break;
            }
        }
        if (rest.endsWith("技术员") && endsWithEngineerTitle(rest.substring(0, rest.length() - "技术员".length()))) {
            position = "技术员";
            rest = rest.substring(0, rest.length() - "技术员".length());
        }

        for (String title : TITLES) {
            if (rest.endsWith(title)) {
                String major = StringUtils.trim(rest.substring(0, rest.length() - title.length()));
                if (StringUtils.isNotBlank(major)) {
                    return new TailParse(major, title, position);
                }
            }
        }
        if (rest.endsWith("技术员")) {
            String major = StringUtils.trim(rest.substring(0, rest.length() - "技术员".length()));
            if (StringUtils.isNotBlank(major)) {
                return new TailParse(major, null, "技术员");
            }
        }
        return new TailParse(StringUtils.trim(body), null, position);
    }

    private static boolean endsWithEngineerTitle(String text) {
        if (StringUtils.isBlank(text)) {
            return false;
        }
        for (String t : List.of("正高级工程师", "高级工程师", "中级工程师", "工程师")) {
            if (text.endsWith(t)) {
                return true;
            }
        }
        return false;
    }

    private static String popSuffix(String text, List<String> suffixes) {
        for (String s : suffixes.stream().sorted(Comparator.comparingInt(String::length).reversed()).toList()) {
            if (text.endsWith(s)) {
                return s;
            }
        }
        return null;
    }

    private static int indexOfAny(String text, String... keys) {
        int min = -1;
        for (String k : keys) {
            int i = text.indexOf(k);
            if (i >= 0 && (min < 0 || i < min)) {
                min = i;
            }
        }
        return min;
    }

    private record TailParse(String major, String title, String position) {
    }
}
