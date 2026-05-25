package org.dromara.rpm.service.support.applyform;

import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.domain.bo.RpmProjectMemberBo;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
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

    /** 在项目中作用（仅从行尾识别） */
    private static final List<String> PROJECT_ROLES = List.of(
        "项目总负责", "项目副负责", "技术顾问", "综合研究"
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
