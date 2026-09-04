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
 * 申报表成员表解析：按「姓名 / 性别 / 年龄 / 学历 / 专业 / 职称 / 职务 / 在项目中作用」列结构识别。
 * 词表见 {@link RpmApplyFormMemberVocabulary}，不写死具体项目人名。
 */
final class RpmApplyFormMemberParser {

    private RpmApplyFormMemberParser() {
    }

    private static RpmApplyFormMemberVocabulary voc() {
        return RpmApplyFormMemberVocabulary.active();
    }

    /** 排除「硕士研」等学历/专业拆行碎片被误识别为姓名。 */
    private static boolean isLikelyMemberName(String name) {
        return isLikelyMemberName(name, false);
    }

    private static boolean isLikelyMemberName(String name, boolean ocrRelaxed) {
        String core = ocrRelaxed ? normalizeOcrMemberName(name) : StringUtils.trim(name);
        if (StringUtils.isBlank(core) || !voc().validMemberName().matcher(core).matches()) {
            return false;
        }
        if (core.contains("硕士") || core.contains("博士") || core.contains("究生")) {
            return false;
        }
        if (core.contains("项目") || core.contains("成员") || core.contains("不超过") || core.contains("主要作用")) {
            return false;
        }
        if (core.length() < 2 || core.length() > 4) {
            return false;
        }
        if (core.matches(".*[A-Za-z].*") || core.matches(".*[|｜_].*")) {
            return false;
        }
        if ("九生".equals(core) || "Case".equals(core) || "Caan".equals(core)) {
            return false;
        }
        return !core.endsWith("科学") && !core.endsWith("工程");
    }

    /** OCR 姓名：优先行首「姓名 性别 年龄」锚点，否则去尾部性别并截取 2～4 汉字。 */
    private static String normalizeOcrMemberName(String name) {
        if (StringUtils.isBlank(name)) {
            return "";
        }
        String trimmed = StringUtils.trim(name);
        Matcher ocrHead = voc().ocrMemberLineHead().matcher(trimmed);
        if (ocrHead.find()) {
            return StringUtils.trim(ocrHead.group(1));
        }
        Matcher strictHead = voc().memberLineHead().matcher(trimmed);
        if (strictHead.find()) {
            return StringUtils.trim(strictHead.group(1));
        }
        Matcher glued = Pattern.compile("^([\\u4e00-\\u9fff]{2,4})[男女]\\d{1,2}.*$").matcher(trimmed);
        if (glued.matches()) {
            return glued.group(1);
        }
        String s = trimmed.replaceAll("[A-Za-z|｜_].*", "");
        Matcher nameGenderAge = Pattern.compile("^([\\u4e00-\\u9fff]{2,4})\\s*[男女]\\s*\\d{0,2}").matcher(s);
        if (nameGenderAge.find()) {
            return nameGenderAge.group(1);
        }
        s = s.replaceAll("[男女]+$", "");
        Matcher han = Pattern.compile("[\\u4e00-\\u9fff]{2,4}").matcher(s);
        if (han.find()) {
            return han.group();
        }
        return s.length() <= 4 ? s : s.substring(0, 4);
    }

    private static String ocrMemberDedupKey(String name) {
        return normalizeOcrMemberName(name);
    }

    private static String pickOcrDisplayName(RpmProjectMemberBo existing, RpmProjectMemberBo row, String key) {
        if (existing != null && isLikelyMemberName(existing.getName(), false)) {
            return StringUtils.trim(existing.getName());
        }
        if (row != null && isLikelyMemberName(row.getName(), false)) {
            return StringUtils.trim(row.getName());
        }
        return key;
    }

    private static void finalizeOcrMemberRow(RpmProjectMemberBo row) {
        if (row == null) {
            return;
        }
        row.setProjectRole(normalizeProjectRole(row.getProjectRole()));
        if (StringUtils.isBlank(row.getGender())) {
            row.setGender("男");
        }
    }

    private static Matcher findValidMemberLineHead(String text) {
        return findValidMemberLineHead(text, false);
    }

    private static Matcher findValidMemberLineHead(String text, boolean ocrRelaxed) {
        if (StringUtils.isBlank(text)) {
            return null;
        }
        Matcher matcher = voc().memberLineInText().matcher(text);
        while (matcher.find()) {
            if (isLikelyMemberName(StringUtils.trim(matcher.group(1)))) {
                return matcher;
            }
        }
        if (!ocrRelaxed) {
            return null;
        }
        Matcher ocrMatcher = voc().ocrMemberLineInText().matcher(text);
        while (ocrMatcher.find()) {
            if (isLikelyMemberName(StringUtils.trim(ocrMatcher.group(1)))) {
                return ocrMatcher;
            }
        }
        return null;
    }

    private static boolean hasValidMemberLineHead(String line) {
        return hasValidMemberLineHead(line, false);
    }

    private static boolean hasValidMemberLineHead(String line, boolean ocrRelaxed) {
        Matcher atStart = voc().memberLineHead().matcher(line);
        if (atStart.find() && isLikelyMemberName(StringUtils.trim(atStart.group(1)))) {
            return true;
        }
        if (findValidMemberLineHead(line) != null) {
            return true;
        }
        if (!ocrRelaxed) {
            return false;
        }
        Matcher ocrStart = voc().ocrMemberLineHead().matcher(line);
        return ocrStart.find() && isLikelyMemberName(StringUtils.trim(ocrStart.group(1)));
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
     * OCR / 扫描 PDF 成员表：多策略解析，按质量选优（避免全量 merge 产生 14+ 噪声人名）。
     */
    static List<RpmProjectMemberBo> parseOcrMemberBlock(String block) {
        if (StringUtils.isBlank(block)) {
            return List.of();
        }
        String flat = memberFlatText(block, true);
        List<RpmProjectMemberBo> merged = bestMemberParse(
            parseClusteredMemberBlock(block, true, true),
            parsePdfMemberFlat(flat),
            parsePdfMemberByLines(block),
            parseOcrMemberFlat(flat),
            parseOcrMemberLines(block),
            parseSegmentMembers(block),
            parseMembersByHeadAnchors(block)
        );
        return filterAndCapOcrMembers(merged);
    }

    /**
     * 合并多路 OCR 成员解析结果（全文 + 成员区裁剪等）：按质量选优并再次降噪封顶，避免 merge 放大至 14+ 人。
     */
    @SafeVarargs
    static List<RpmProjectMemberBo> combineOcrMemberCandidates(List<RpmProjectMemberBo>... candidates) {
        return filterAndCapOcrMembers(selectBestOcrMemberCandidates(candidates));
    }

    /** 全文 OCR 与成员区 OCR 合并：按规范化姓名去重、字段互补后封顶。 */
    static List<RpmProjectMemberBo> mergeAndCapOcrMembers(
        List<RpmProjectMemberBo> first, List<RpmProjectMemberBo> second) {
        if ((first == null || first.isEmpty()) && (second == null || second.isEmpty())) {
            return List.of();
        }
        if (first == null || first.isEmpty()) {
            return filterAndCapOcrMembers(second);
        }
        if (second == null || second.isEmpty()) {
            return filterAndCapOcrMembers(first);
        }
        return filterAndCapOcrMembers(mergeOcrMemberResults(first, second));
    }

    static List<RpmProjectMemberBo> mergeOcrMemberResults(
        List<RpmProjectMemberBo> first, List<RpmProjectMemberBo> second) {
        Map<String, RpmProjectMemberBo> byKey = new LinkedHashMap<>();
        mergeOcrInto(byKey, first);
        mergeOcrInto(byKey, second);
        return new ArrayList<>(byKey.values());
    }

    private static void mergeOcrInto(Map<String, RpmProjectMemberBo> byKey, List<RpmProjectMemberBo> list) {
        if (list == null) {
            return;
        }
        for (RpmProjectMemberBo row : list) {
            if (row == null || StringUtils.isBlank(row.getName())) {
                continue;
            }
            String key = ocrMemberDedupKey(row.getName());
            if (StringUtils.isBlank(key) || !isLikelyMemberName(key, true)) {
                continue;
            }
            RpmProjectMemberBo existing = byKey.get(key);
            RpmProjectMemberBo merged = existing == null ? copyMemberRow(row) : unionMemberFields(existing, row);
            merged.setName(pickOcrDisplayName(existing, row, key));
            finalizeOcrMemberRow(merged);
            byKey.put(key, merged);
        }
    }

    @SafeVarargs
    private static List<RpmProjectMemberBo> selectBestOcrMemberCandidates(List<RpmProjectMemberBo>... candidates) {
        List<RpmProjectMemberBo> best = List.of();
        int bestScore = -1;
        List<List<RpmProjectMemberBo>> filteredLists = new ArrayList<>();
        if (candidates != null) {
            for (List<RpmProjectMemberBo> list : candidates) {
                if (list == null || list.isEmpty()) {
                    continue;
                }
                List<RpmProjectMemberBo> filtered = filterOcrMemberRowsRelaxed(list);
                filteredLists.add(filtered);
                int score = scoreOcrMemberList(filtered);
                if (score > bestScore) {
                    bestScore = score;
                    best = filtered;
                }
            }
            for (int i = 0; i < filteredLists.size(); i++) {
                for (int j = i + 1; j < filteredLists.size(); j++) {
                    List<RpmProjectMemberBo> merged = filterOcrMemberRowsRelaxed(
                        mergeMemberResults(filteredLists.get(i), filteredLists.get(j)));
                    int score = scoreOcrMemberList(merged);
                    if (score > bestScore) {
                        bestScore = score;
                        best = merged;
                    }
                }
            }
        }
        return best;
    }

    /** 选优阶段：仅姓名降噪，保留 OCR 年龄噪声行供后续 merge/封顶。 */
    private static List<RpmProjectMemberBo> filterOcrMemberRowsRelaxed(List<RpmProjectMemberBo> rows) {
        if (rows == null || rows.isEmpty()) {
            return List.of();
        }
        Map<String, RpmProjectMemberBo> byName = new LinkedHashMap<>();
        for (RpmProjectMemberBo row : rows) {
            if (row == null || StringUtils.isBlank(row.getName())) {
                continue;
            }
            String key = ocrMemberDedupKey(row.getName());
            if (StringUtils.isBlank(key) || !isLikelyMemberName(key, true)) {
                continue;
            }
            RpmProjectMemberBo existing = byName.get(key);
            RpmProjectMemberBo candidate = copyMemberRow(row);
            candidate.setName(pickOcrDisplayName(existing, row, key));
            if (existing == null || memberOcrRowQualityScore(candidate) > memberOcrRowQualityScore(existing)) {
                finalizeOcrMemberRow(candidate);
                byName.put(key, candidate);
            }
        }
        return new ArrayList<>(byName.values());
    }

    private static List<RpmProjectMemberBo> filterOcrMemberRows(List<RpmProjectMemberBo> rows) {
        if (rows == null || rows.isEmpty()) {
            return List.of();
        }
        Map<String, RpmProjectMemberBo> byName = new LinkedHashMap<>();
        for (RpmProjectMemberBo row : rows) {
            if (!isValidOcrMemberRow(row)) {
                continue;
            }
            String name = StringUtils.trim(row.getName());
            RpmProjectMemberBo existing = byName.get(name);
            if (existing == null || memberCompleteness(row) > memberCompleteness(existing)) {
                byName.put(name, copyMemberRow(row));
            }
        }
        return new ArrayList<>(byName.values());
    }

    private static boolean isValidOcrMemberRow(RpmProjectMemberBo row) {
        if (row == null || !isLikelyMemberName(row.getName())) {
            return false;
        }
        if (row.getAge() != null && (row.getAge() < 16 || row.getAge() > 75)) {
            return false;
        }
        if (StringUtils.isNotBlank(row.getGender()) && !row.getGender().matches("[男女]")) {
            return false;
        }
        return true;
    }

    private static int scoreOcrMemberList(List<RpmProjectMemberBo> members) {
        if (members == null || members.isEmpty()) {
            return 0;
        }
        int n = members.size();
        int sizeScore;
        if (n >= 7 && n <= 9) {
            sizeScore = 200;
        } else if (n >= 5 && n <= 10) {
            sizeScore = 120;
        } else if (n > 10) {
            sizeScore = Math.max(0, 80 - (n - 10) * 15);
        } else {
            sizeScore = n * 12;
        }
        int completeness = members.stream().mapToInt(RpmApplyFormMemberParser::memberCompleteness).sum();
        return sizeScore + completeness;
    }

    /** OCR 成员上限与 {@link ParseOptions#maxMembersHint} 默认 10 对齐。 */
    private static List<RpmProjectMemberBo> filterAndCapOcrMembers(List<RpmProjectMemberBo> members) {
        if (members == null || members.isEmpty()) {
            return List.of();
        }
        List<RpmProjectMemberBo> filtered = filterOcrMemberRowsRelaxed(members);
        if (filtered.size() <= 10) {
            return new ArrayList<>(filtered);
        }
        return filtered.stream()
            .sorted(Comparator.comparingInt(RpmApplyFormMemberParser::memberOcrRowQualityScore).reversed())
            .limit(10)
            .toList();
    }

    private static int memberOcrRowQualityScore(RpmProjectMemberBo row) {
        if (row == null) {
            return 0;
        }
        int score = memberCompleteness(row);
        if (row.getAge() != null && row.getAge() >= 18 && row.getAge() <= 70) {
            score += 15;
        } else if (row.getAge() != null && row.getAge() >= 16 && row.getAge() <= 75) {
            score += 5;
        }
        if (isLikelyMemberName(row.getName(), false)) {
            score += 12;
        }
        if (StringUtils.isNotBlank(row.getGender()) && row.getGender().matches("[男女]")) {
            score += 3;
        }
        String role = row.getProjectRole();
        if (StringUtils.isNotBlank(role) && voc().projectRoles().contains(role)) {
            score += 4;
        }
        return score;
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
            if (existing == null) {
                byName.put(name, copyMemberRow(row));
            } else if (memberCompleteness(row) > memberCompleteness(existing)) {
                byName.put(name, unionMemberFields(row, existing));
            } else {
                byName.put(name, unionMemberFields(existing, row));
            }
        }
    }

    private static RpmProjectMemberBo copyMemberRow(RpmProjectMemberBo row) {
        RpmProjectMemberBo copy = new RpmProjectMemberBo();
        copy.setName(row.getName());
        copy.setGender(row.getGender());
        copy.setAge(row.getAge());
        copy.setEducation(row.getEducation());
        copy.setMajor(row.getMajor());
        copy.setTitle(row.getTitle());
        copy.setPosition(row.getPosition());
        copy.setProjectRole(row.getProjectRole());
        return copy;
    }

    private static RpmProjectMemberBo unionMemberFields(RpmProjectMemberBo keep, RpmProjectMemberBo fill) {
        RpmProjectMemberBo out = copyMemberRow(keep);
        if (StringUtils.isBlank(out.getGender()) && StringUtils.isNotBlank(fill.getGender())) {
            out.setGender(fill.getGender());
        }
        if (out.getAge() == null && fill.getAge() != null) {
            out.setAge(fill.getAge());
        }
        if (StringUtils.isBlank(out.getEducation()) && StringUtils.isNotBlank(fill.getEducation())) {
            out.setEducation(fill.getEducation());
        }
        if (StringUtils.isBlank(out.getMajor()) && isLikelyMajorValue(fill.getMajor())) {
            out.setMajor(fill.getMajor());
        } else if (isLikelyMajorValue(fill.getMajor()) && !isLikelyMajorValue(out.getMajor())) {
            out.setMajor(fill.getMajor());
        }
        if (StringUtils.isBlank(out.getTitle()) && StringUtils.isNotBlank(fill.getTitle())) {
            out.setTitle(fill.getTitle());
        }
        if (StringUtils.isBlank(out.getPosition()) && StringUtils.isNotBlank(fill.getPosition())) {
            out.setPosition(fill.getPosition());
        }
        if (StringUtils.isBlank(out.getProjectRole()) && StringUtils.isNotBlank(fill.getProjectRole())) {
            out.setProjectRole(fill.getProjectRole());
        }
        return out;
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
        return parseClusteredMemberBlock(block, false, false);
    }

    /**
     * 仅按「姓名 性别 年龄」行首切分，角色可从片段中推断或默认「综合研究」。
     */
    static List<RpmProjectMemberBo> parseMembersByHeadAnchors(String block) {
        return parseClusteredMemberBlock(block, true, true);
    }

    private static List<RpmProjectMemberBo> parseClusteredMemberBlock(String block, boolean ocrPrepare, boolean relaxed) {
        if (StringUtils.isBlank(block)) {
            return List.of();
        }
        List<String> buffers = clusterMemberLineBuffers(block, ocrPrepare);
        List<RpmProjectMemberBo> members = new ArrayList<>();
        for (String buf : buffers) {
            RpmProjectMemberBo row = relaxed
                ? parseMemberBufferRelaxed(buf, ocrPrepare)
                : parseMemberBuffer(buf, ocrPrepare);
            if (row != null && StringUtils.isNotBlank(row.getName())) {
                members.add(row);
            }
        }
        return members;
    }

    /**
     * 按「姓名 性别 年龄」行首切分成员行；已完成成员后的碎片作为下一成员前缀，未完成则拼入当前成员。
     */
    private static List<String> clusterMemberLineBuffers(String block, boolean ocrPrepare) {
        List<String> buffers = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        StringBuilder pendingPrefix = new StringBuilder();
        for (String rawLine : block.split("\\R")) {
            String line = normalizeMemberLine(rawLine, ocrPrepare);
            if (StringUtils.isBlank(line) || isMemberHeaderLine(line) || isMemberNoiseLine(line)) {
                continue;
            }
            if (hasValidMemberLineHead(line, ocrPrepare)) {
                if (current.length() > 0) {
                    buffers.add(current.toString());
                }
                current = new StringBuilder();
                if (pendingPrefix.length() > 0) {
                    current.append(pendingPrefix).append(' ');
                    pendingPrefix.setLength(0);
                }
                current.append(line);
            } else if (current.length() > 0) {
                if (memberBufferHasRole(current.toString()) && memberBufferIsComplete(current.toString())) {
                    if (isMemberContinuationLine(line)) {
                        current.append(' ').append(line);
                    } else {
                        if (pendingPrefix.length() > 0) {
                            pendingPrefix.append(' ');
                        }
                        pendingPrefix.append(line);
                    }
                } else {
                    current.append(' ').append(line);
                }
            } else if (pendingPrefix.length() > 0) {
                pendingPrefix.append(' ').append(line);
            } else {
                pendingPrefix.append(line);
            }
        }
        if (current.length() > 0) {
            buffers.add(current.toString());
        }
        return buffers;
    }

    private static String normalizeMemberLine(String rawLine, boolean ocrPrepare) {
        if (ocrPrepare) {
            return RpmApplyFormOcrTextNormalizer.prepareMemberRaw(rawLine).replaceAll("\\s{2,}", " ").trim();
        }
        return StringUtils.trim(rawLine).replace('\u00a0', ' ').replaceAll("\\s{2,}", " ").trim();
    }

    private static String flattenMemberBuffer(String buffer, boolean ocrPrepare) {
        if (ocrPrepare) {
            return RpmApplyFormOcrTextNormalizer.prepareMemberRaw(buffer)
                .replaceAll("\\R+", " ")
                .replaceAll("\\s{2,}", " ")
                .trim();
        }
        return buffer.replaceAll("\\R+", " ").replaceAll("\\s{2,}", " ").trim();
    }

    /** 成员 buffer 是否已具备角色且学历/专业碎片已闭合（可开始累积下一成员前缀）。 */
    private static boolean memberBufferIsComplete(String buffer) {
        if (!memberBufferHasRole(buffer)) {
            return false;
        }
        String flat = buffer.replaceAll("\\R+", " ").replaceAll("\\s{2,}", " ").trim();
        String compact = flat.replace(" ", "");
        if (compact.contains("硕士研") && !compact.contains("究生")) {
            return false;
        }
        if (compact.contains("博士研") && !compact.contains("究生")) {
            return false;
        }
        if (findEducationToken(flat) != null) {
            if (looksLikeMajorSuffixOnly(flat)) {
                return true;
            }
            if ((compact.contains("硕士研") && compact.contains("究生"))
                || (compact.contains("博士研") && compact.contains("究生"))) {
                return true;
            }
            RpmProjectMemberBo probe = tryParseMemberFlat(flat);
            return probe != null && StringUtils.isNotBlank(probe.getMajor());
        }
        return compact.contains("硕士研") && compact.contains("究生")
            || compact.contains("博士研") && compact.contains("究生");
    }

    /** 行尾是否为专业名拆行残留（如「技术」接在「计算机科学与」之后）。 */
    private static boolean looksLikeMajorSuffixOnly(String flat) {
        if (StringUtils.isBlank(flat)) {
            return false;
        }
        String tail = flat.trim();
        int lastSpace = tail.lastIndexOf(' ');
        String lastToken = lastSpace >= 0 ? tail.substring(lastSpace + 1) : tail;
        return lastToken.length() <= 4 && !lastToken.matches(".*\\d.*")
            && !lastToken.contains("研") && !lastToken.contains("究生");
    }

    /** 当前成员已完整后，该行是否为同一成员的续行碎片（非下一成员前缀）。 */
    private static boolean isMemberContinuationLine(String line) {
        if (StringUtils.isBlank(line)) {
            return false;
        }
        if (hasValidMemberLineHead(line, true)) {
            return false;
        }
        if (line.startsWith("硕士研") || line.startsWith("博士研") || line.startsWith("计算机科学")) {
            return false;
        }
        if (line.startsWith("究生") || line.startsWith("学、")) {
            return true;
        }
        return line.length() <= 4 && !line.matches(".*\\d.*");
    }

    private static boolean memberBufferHasRole(String buffer) {
        return inferRoleFromText(buffer) != null;
    }

    private static String inferRoleFromText(String text) {
        if (StringUtils.isBlank(text)) {
            return null;
        }
        String flat = text.replaceAll("\\R+", " ").replaceAll("\\s{2,}", " ").trim();
        for (String role : voc().projectRoles().stream().sorted(Comparator.comparingInt(String::length).reversed()).toList()) {
            if (flat.contains(role)) {
                return role;
            }
        }
        return null;
    }

    private static RpmProjectMemberBo parseMemberBuffer(String buffer, boolean ocrPrepare) {
        return parseMemberBufferRelaxed(buffer, ocrPrepare);
    }

    private static RpmProjectMemberBo parseMemberBufferRelaxed(String buffer, boolean ocrPrepare) {
        if (StringUtils.isBlank(buffer)) {
            return null;
        }
        String flat = flattenMemberBuffer(buffer, ocrPrepare);
        if (!ocrPrepare) {
            RpmProjectMemberBo fragmented = parseFragmentedPdfMemberFlat(flat);
            if (fragmented != null) {
                return fragmented;
            }
        }
        RpmProjectMemberBo anchored = parseMemberFromHeadAnchoredFlat(flat, ocrPrepare);
        if (anchored != null && StringUtils.isNotBlank(anchored.getMajor())) {
            return anchored;
        }
        HeadAnchoredParts parts = resolveHeadAnchoredParts(flat, ocrPrepare);
        if (parts != null) {
            String name = StringUtils.trim(parts.head().name());
            if (isLikelyMemberName(name, ocrPrepare)) {
                String role = parts.role();
                if (role == null) {
                    role = inferRoleFromText(flat);
                }
                if (role == null) {
                    role = "综合研究";
                }
                RpmProjectMemberBo headRow = buildPdfMemberRow(
                    name, parts.head().gender(), parts.head().age(), parts.blob(), normalizeProjectRole(role));
                if (headRow != null) {
                    if (anchored == null || memberCompleteness(headRow) >= memberCompleteness(anchored)) {
                        return headRow;
                    }
                    return unionMemberFields(headRow, anchored);
                }
            }
        }
        if (anchored != null) {
            return anchored;
        }
        RpmProjectMemberBo row = tryParseMemberFlat(flat, ocrPrepare);
        if (row != null) {
            return row;
        }
        return null;
    }

    /** PDF 多行拆列：优先用 prefix + 姓名行尾合并出完整 blob，避免 ocrMemberRow 在角色处截断。 */
    private static RpmProjectMemberBo parseFragmentedPdfMemberFlat(String flat) {
        Matcher search = voc().memberLineInText().matcher(flat);
        RpmProjectMemberBo best = null;
        int bestScore = -1;
        while (search.find()) {
            String name = StringUtils.trim(search.group(1));
            if (!isLikelyMemberName(name)) {
                continue;
            }
            String prefix = flat.substring(0, search.start()).trim();
            String after = flat.substring(search.start()).trim();
            Matcher head = voc().memberBufferHead().matcher(after);
            if (!head.matches() || head.groupCount() < 4) {
                continue;
            }
            int age;
            try {
                age = Integer.parseInt(StringUtils.trim(head.group(3)));
            } catch (NumberFormatException ex) {
                continue;
            }
            String tail = StringUtils.trim(head.group(4));
            String role = popSuffix(tail, voc().projectRoles());
            if (role == null) {
                role = inferRoleFromText(after);
            }
            if (role == null) {
                role = inferRoleFromText(flat);
            }
            if (role == null) {
                continue;
            }
            String body = stripRoleFromTail(tail, role);
            String blob = joinMemberBlob(prefix, body);
            RpmProjectMemberBo row = buildPdfMemberRow(
                name, head.group(2), age, blob, normalizeProjectRole(role));
            if (row == null) {
                continue;
            }
            int score = memberCompleteness(row) + blob.length();
            if (score > bestScore) {
                bestScore = score;
                best = row;
            }
        }
        return best;
    }

    private record BufferHeadMatch(String name, String gender, int age, String tail) {
    }

    private static BufferHeadMatch matchMemberBufferHead(String flat, boolean ocrPrepare) {
        Matcher strict = voc().memberBufferHead().matcher(flat);
        if (strict.matches() && strict.groupCount() >= 4) {
            try {
                int age = Integer.parseInt(StringUtils.trim(strict.group(3)));
                return new BufferHeadMatch(
                    strict.group(1), strict.group(2), age, strict.group(4));
            } catch (NumberFormatException ignored) {
                // strict head matched but age column is OCR noise; try relaxed head below
            }
        }
        if (!ocrPrepare) {
            return null;
        }
        Matcher relaxed = voc().ocrMemberBufferHead().matcher(flat);
        if (relaxed.matches() && relaxed.groupCount() >= 3) {
            try {
                String name = StringUtils.trim(relaxed.group(1));
                if (!isLikelyMemberName(name)) {
                    return null;
                }
                int age = Integer.parseInt(StringUtils.trim(relaxed.group(2)));
                String gender = extractGenderFromFlat(flat);
                return new BufferHeadMatch(name, gender, age, relaxed.group(3));
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private static String extractGenderFromFlat(String flat) {
        Matcher gender = Pattern.compile("[男女]").matcher(flat);
        if (gender.find()) {
            return gender.group();
        }
        return "男";
    }

    private static RpmProjectMemberBo tryParseMemberFlat(String flat) {
        return tryParseMemberFlat(flat, false);
    }

    private static RpmProjectMemberBo tryParseMemberFlat(String flat, boolean ocrPrepare) {
        RpmProjectMemberBo row = parseMemberFromHeadAnchoredFlat(flat, ocrPrepare);
        if (row != null) {
            return row;
        }
        if (ocrPrepare) {
            row = parseOcrMemberLine(flat);
            if (row != null) {
                return row;
            }
        } else if (!flat.contains("硕士研") && !flat.contains("博士研") && !flat.contains("计算机科学与")) {
            row = parseOcrMemberLine(flat);
            if (row != null) {
                return row;
            }
        }
        row = parsePdfMemberLine(flat);
        if (row != null) {
            return row;
        }
        row = parsePdfMemberLineNoEducation(flat);
        if (row != null) {
            return row;
        }
        if (looksLikeSingleMemberSegment(flat)) {
            return parseOneSegment(flat.replace(" ", ""));
        }
        return null;
    }

    private static boolean looksLikeSingleMemberSegment(String flat) {
        if (StringUtils.isBlank(flat)) {
            return false;
        }
        Matcher search = voc().memberLineInText().matcher(flat);
        int heads = 0;
        while (search.find()) {
            if (isLikelyMemberName(StringUtils.trim(search.group(1)))) {
                heads++;
            }
        }
        return heads <= 1;
    }

    /**
     * PDF 行内学历列常为空（碎片在上一行）：姓名 性别 年龄 职称 职务 角色。
     */
    private static RpmProjectMemberBo parsePdfMemberLineNoEducation(String line) {
        Matcher head = voc().memberBufferHead().matcher(line.trim());
        if (!head.matches() || head.groupCount() < 4) {
            return null;
        }
        String name = StringUtils.trim(head.group(1));
        if (!isLikelyMemberName(name)) {
            return null;
        }
        int age;
        try {
            age = Integer.parseInt(StringUtils.trim(head.group(3)));
        } catch (NumberFormatException ex) {
            return null;
        }
        String tail = StringUtils.trim(head.group(4));
        String rawRole = popSuffix(tail, voc().projectRoles());
        if (rawRole == null) {
            rawRole = inferRoleFromText(tail);
        }
        if (rawRole == null) {
            return null;
        }
        String body = stripRoleFromTail(tail, rawRole);
        return buildPdfMemberRow(name, head.group(2), age, body,
            normalizeProjectRole(rawRole));
    }

    /** 姓名行首 + 前缀/后缀碎片合并为完整成员（PDF 多行成员表核心路径）。 */
    private static RpmProjectMemberBo parseMemberFromHeadAnchoredFlat(String flat, boolean ocrPrepare) {
        HeadAnchoredParts parts = resolveHeadAnchoredParts(flat, ocrPrepare);
        if (parts == null) {
            return null;
        }
        String name = StringUtils.trim(parts.head().name());
        if (!isLikelyMemberName(name, ocrPrepare)) {
            return null;
        }
        String role = parts.role();
        if (role == null) {
            role = inferRoleFromText(flat);
        }
        if (role == null) {
            role = "综合研究";
        }
        return buildPdfMemberRow(
            name, parts.head().gender(), parts.head().age(), parts.blob(), normalizeProjectRole(role));
    }

    private record HeadAnchoredParts(BufferHeadMatch head, String blob, String role) {
    }

    private static HeadAnchoredParts resolveHeadAnchoredParts(String flat, boolean ocrPrepare) {
        if (StringUtils.isBlank(flat)) {
            return null;
        }
        Matcher headSearch = findValidMemberLineHead(flat, ocrPrepare);
        if (headSearch == null) {
            return null;
        }
        String prefix = flat.substring(0, headSearch.start()).trim();
        String after = flat.substring(headSearch.start()).trim();
        BufferHeadMatch head = matchMemberBufferHead(after, ocrPrepare);
        if (head == null) {
            return null;
        }
        return buildHeadAnchoredParts(prefix, after, head, flat);
    }

    private static HeadAnchoredParts buildHeadAnchoredParts(
        String prefix, String after, BufferHeadMatch head, String flat) {
        String tail = StringUtils.trim(head.tail());
        String rawRole = popSuffix(tail, voc().projectRoles());
        if (rawRole == null) {
            rawRole = inferRoleFromText(after);
        }
        if (rawRole == null) {
            rawRole = inferRoleFromText(flat);
        }
        String body = rawRole != null ? stripRoleFromTail(tail, rawRole) : tail;
        String blob = joinMemberBlob(prefix, body);
        return new HeadAnchoredParts(head, blob, rawRole);
    }

    private static String joinMemberBlob(String prefix, String body) {
        if (StringUtils.isBlank(prefix)) {
            return StringUtils.trim(body);
        }
        if (StringUtils.isBlank(body)) {
            return StringUtils.trim(prefix);
        }
        return (prefix + " " + body).replaceAll("\\s{2,}", " ").trim();
    }

    private static String stripRoleFromTail(String tail, String role) {
        if (StringUtils.isBlank(tail) || StringUtils.isBlank(role)) {
            return StringUtils.trim(tail);
        }
        if (tail.endsWith(role)) {
            return tail.substring(0, tail.length() - role.length()).trim();
        }
        if (tail.contains(role)) {
            return tail.replace(role, " ").replaceAll("\\s{2,}", " ").trim();
        }
        return tail.trim();
    }

    private static String memberFlatText(String block, boolean ocrPrepare) {
        String stripped = stripMemberHeader(block);
        String flat = ocrPrepare
            ? RpmApplyFormOcrTextNormalizer.prepareMemberRaw(stripped)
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
        Matcher m = voc().memberSegment().matcher(data);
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
            String line = RpmApplyFormOcrTextNormalizer.prepareMemberRaw(rawLine)
                .replaceAll("\\s{2,}", " ").trim();
            if (StringUtils.isBlank(line) || isMemberHeaderLine(line) || isMemberNoiseLine(line)) {
                continue;
            }
            RpmProjectMemberBo row = parseOcrMemberLine(line);
            if (row == null) {
                row = parseMemberBufferRelaxed(line, true);
            }
            if (row != null && StringUtils.isNotBlank(row.getName())) {
                members.add(row);
            }
        }
        return members;
    }

    static RpmProjectMemberBo parseOcrMemberLine(String line) {
        Matcher m = voc().ocrMemberRow().matcher(line);
        RpmProjectMemberBo best = null;
        int bestEnd = -1;
        while (m.find()) {
            String name = StringUtils.trim(m.group(1));
            if (!isLikelyMemberName(name, true)) {
                continue;
            }
            if (m.end() <= bestEnd) {
                continue;
            }
            String gender = m.group(2) != null ? m.group(2) : "男";
            best = buildPdfMemberRow(name, gender, Integer.parseInt(m.group(3)), m.group(4),
                normalizeProjectRole(m.group(5)));
            bestEnd = m.end();
        }
        return best;
    }

    static List<RpmProjectMemberBo> parsePdfMemberBlock(String block) {
        if (StringUtils.isBlank(block)) {
            return List.of();
        }
        String flat = memberFlatText(block, false);
        List<RpmProjectMemberBo> clustered = parseClusteredMemberBlock(block, false, true);
        List<RpmProjectMemberBo> byLines = parsePdfMemberByLines(block);
        List<RpmProjectMemberBo> byFlat = parsePdfMemberFlat(flat);
        if (!clustered.isEmpty()) {
            return mergeMemberResults(clustered, byLines, byFlat);
        }
        return bestMemberParse(byLines, byFlat, parseSegmentMembers(block));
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
                row = parsePdfMemberLineNoEducation(line);
            }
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
        Matcher m = voc().ocrMemberRow().matcher(flat);
        List<RpmProjectMemberBo> members = new ArrayList<>();
        while (m.find()) {
            String name = StringUtils.trim(m.group(1));
            if (!voc().validMemberName().matcher(name).matches()) {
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
        Matcher m = voc().pdfMemberRow().matcher(flat);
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
        String rest = education != null ? removeEducationFragment(body, education) : body;
        rest = coalesceSplitTitleFragments(repairTitleFragmentsInBlob(StringUtils.trim(rest)));
        TailParse parsed = extractTitlePositionMajor(rest);
        row.setMajor(sanitizeMajorValue(parsed.major()));
        row.setTitle(parsed.title());
        row.setPosition(parsed.position());
        return row;
    }

    /** 从已去除学历的 blob 中提取职务 → 职称 → 专业（PDF 字段顺序与 DOCX 列顺序不一致，不能仅依赖行尾匹配）。 */
    private static TailParse extractTitlePositionMajor(String text) {
        String rest = coalesceSplitTitleFragments(repairTitleFragmentsInBlob(StringUtils.trim(text)));
        if (StringUtils.isBlank(rest)) {
            return new TailParse(null, null, null);
        }
        for (String role : voc().projectRoles()) {
            if (StringUtils.isNotBlank(role)) {
                rest = removeKnownToken(rest, role);
            }
        }
        String position = extractKnownToken(rest, voc().positions());
        if (position != null) {
            rest = removeKnownToken(rest, position);
        }
        String title = extractKnownToken(rest,
            voc().titles().stream().filter(t -> !"技术员".equals(t)).toList());
        if (title != null) {
            rest = removeKnownToken(rest, title);
        }
        if (rest.contains("技术员")) {
            if (position == null) {
                position = "技术员";
            }
            rest = removeKnownToken(rest, "技术员");
        }
        rest = normalizeMajorText(StringUtils.trim(rest));
        return new TailParse(StringUtils.isBlank(rest) ? null : rest, title, position);
    }

    private static String extractKnownToken(String text, List<String> tokens) {
        if (StringUtils.isBlank(text) || tokens == null || tokens.isEmpty()) {
            return null;
        }
        String fromEnd = extractKnownTokenFromEnd(text, tokens);
        if (fromEnd != null) {
            return fromEnd;
        }
        return tokens.stream()
            .filter(StringUtils::isNotBlank)
            .sorted(Comparator.comparingInt(String::length).reversed())
            .filter(text::contains)
            .findFirst()
            .orElse(null);
    }

    private static String extractKnownTokenFromEnd(String text, List<String> tokens) {
        if (StringUtils.isBlank(text) || tokens == null || tokens.isEmpty()) {
            return null;
        }
        String compact = text.replace(" ", "");
        return tokens.stream()
            .filter(StringUtils::isNotBlank)
            .sorted(Comparator.comparingInt(String::length).reversed())
            .filter(token -> text.endsWith(token) || compact.endsWith(token.replace(" ", "")))
            .findFirst()
            .orElse(null);
    }

    private static String removeKnownToken(String text, String token) {
        if (StringUtils.isBlank(text) || StringUtils.isBlank(token)) {
            return StringUtils.trim(text);
        }
        return text.replace(token, " ").replaceAll("\\s{2,}", " ").trim();
    }

    private static String removeKnownTokenFromEnd(String text, String token) {
        if (StringUtils.isBlank(text) || StringUtils.isBlank(token)) {
            return StringUtils.trim(text);
        }
        if (text.endsWith(token)) {
            return text.substring(0, text.length() - token.length()).trim();
        }
        String compact = text.replace(" ", "");
        String compactToken = token.replace(" ", "");
        if (compact.endsWith(compactToken)) {
            return compact.substring(0, compact.length() - compactToken.length()).trim();
        }
        return removeKnownToken(text, token);
    }

    private static String stripKnownTitle(String text) {
        return extractKnownToken(text,
            voc().titles().stream().filter(t -> !"技术员".equals(t)).toList());
    }

    private static String coalesceSplitTitleFragments(String text) {
        if (StringUtils.isBlank(text)) {
            return text;
        }
        String s = text;
        if (s.contains("正高级工程") && !s.contains("正高级工程师")) {
            s = s.replace("正高级工程", "正高级工程师");
            s = s.replaceAll("(?<=正高级工程师)\\s*师\\b", "");
            s = s.replaceAll("\\s+师\\b", " ");
        }
        if (s.contains("高级工程") && !s.contains("高级工程师") && !s.contains("正高级工程师")) {
            s = s.replace("高级工程", "高级工程师");
            s = s.replaceAll("(?<=高级工程师)\\s*师\\b", "");
            s = s.replaceAll("\\s+师\\b", " ");
        }
        return s.replaceAll("\\s{2,}", " ").trim();
    }

    private static String repairTitleFragmentsInBlob(String text) {
        if (StringUtils.isBlank(text)) {
            return text;
        }
        return text
            .replaceAll("正高级工程\\s*师", "正高级工程师")
            .replaceAll("高级工程\\s*师", "高级工程师")
            .replaceAll("中级工程\\s*师", "中级工程师")
            .replaceAll("\\s{2,}", " ")
            .trim();
    }

    private static String normalizeMajorText(String major) {
        if (StringUtils.isBlank(major)) {
            return major;
        }
        String s = major
            .replaceAll("(?<=[、，])\\s+", "")
            .replaceAll("\\s+(?=[学、])", "")
            .replaceAll("\\s{2,}", " ")
            .trim();
        s = s.replaceAll("矿物学、岩石\\s*学、矿床学", "矿物学、岩石学、矿床学");
        if (s.contains("正高级") && !s.contains("正高级工程师")) {
            s = s.replaceAll("正高级(?:工程)?\\s*", "");
        }
        if (s.contains("高级") && !s.contains("高级工程师") && !s.contains("正高级工程师")) {
            s = s.replaceAll("^高级\\s+", "");
        }
        if (s.contains("矿物学、岩石") && s.contains("矿床学") && !s.contains("岩石学")) {
            s = s.replace("矿物学、岩石", "矿物学、岩石学");
        }
        if (s.contains("矿物学、岩石") && s.contains("、矿床学") && !s.contains("岩石学")) {
            s = s.replace("矿物学、岩石", "矿物学、岩石学");
        }
        if (s.contains("矿物学、岩石") && s.contains("学、矿床学")) {
            s = s.replace("学、矿床学", "、矿床学");
        }
        if (s.matches(".*、岩石、.*") && !s.contains("岩石学")) {
            s = s.replace("、岩石、", "、岩石学、");
        }
        if (s.contains("地下水科学") && !s.contains("地下水科学与工程")) {
            s = s.replaceAll("地下水科学(?:与)?\\s*工程?", "地下水科学与工程");
        }
        if (s.contains("计算机科学") && !s.contains("计算机科学与技术")) {
            s = s.replaceAll("计算机科学(?:与)?\\s*技术?", "计算机科学与技术");
        }
        if (s.matches(".*岩石\\s*学、.*")) {
            s = s.replaceAll("岩石\\s*学、", "岩石学、");
        }
        if (s.matches(".*科学(?:与)?\\s+工程$")) {
            s = s.replaceAll("科学(?:与)?\\s+工程$", "科学与工程");
        }
        if (s.endsWith("主任") && !s.endsWith("主任工程师") && !s.endsWith("主任助理")) {
            s = s.substring(0, s.length() - "主任".length()).trim();
        }
        s = s.replaceAll("\\s+师$", "");
        return s.trim();
    }

    private static String sanitizeMajorValue(String major) {
        if (StringUtils.isBlank(major)) {
            return null;
        }
        String strippedHeader = StringUtils.trim(major).replaceFirst("^项目组主要成员情况\\s*", "");
        String normalized = stripEmbeddedTitlePositionTokens(normalizeMajorText(strippedHeader));
        if (!isLikelyMajorValue(normalized)) {
            return null;
        }
        for (String title : voc().titles()) {
            if (StringUtils.isBlank(title)) {
                continue;
            }
            if (normalized.endsWith(title) && normalized.length() > title.length()) {
                String stripped = stripEmbeddedTitlePositionTokens(
                    normalizeMajorText(normalized.substring(0, normalized.length() - title.length())));
                if (isLikelyMajorValue(stripped)) {
                    normalized = stripped;
                }
            }
        }
        for (String position : voc().positions()) {
            if (StringUtils.isBlank(position)) {
                continue;
            }
            if (normalized.endsWith(position) && normalized.length() > position.length()) {
                String stripped = stripEmbeddedTitlePositionTokens(
                    normalizeMajorText(normalized.substring(0, normalized.length() - position.length())));
                if (isLikelyMajorValue(stripped)) {
                    normalized = stripped;
                }
            }
        }
        return isLikelyMajorValue(normalized) ? normalized : null;
    }

    /** 去除专业串中误混入的职称/职务词（PDF 多行拆列时常见）。 */
    private static String stripEmbeddedTitlePositionTokens(String major) {
        if (StringUtils.isBlank(major)) {
            return major;
        }
        String s = major;
        for (String token : voc().titles()) {
            if (StringUtils.isNotBlank(token)) {
                s = removeKnownToken(s, token);
            }
        }
        for (String token : voc().positions()) {
            if (StringUtils.isNotBlank(token)) {
                s = removeKnownToken(s, token);
            }
        }
        for (String role : voc().projectRoles()) {
            if (StringUtils.isNotBlank(role)) {
                s = removeKnownToken(s, role);
            }
        }
        return normalizeMajorText(s);
    }

    private static boolean isLikelyMajorValue(String major) {
        if (StringUtils.isBlank(major)) {
            return false;
        }
        String value = StringUtils.trim(major);
        if (voc().titles().contains(value) || voc().positions().contains(value)) {
            return false;
        }
        if ("技术员".equals(value) || "工程师".equals(value) || "研究生".equals(value) || "究生".equals(value)) {
            return false;
        }
        if (value.matches("^(硕士|博士|本科|专科|高中).*") && value.length() <= 6) {
            return false;
        }
        return value.length() >= 2;
    }

    private static String trimSuffixBeforeNextMember(String suffix) {
        if (StringUtils.isBlank(suffix)) {
            return "";
        }
        Matcher next = voc().pdfMemberRow().matcher(suffix);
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
        String compact = text.replace(" ", "").replace("\u00A0", "");
        // 常见 OCR/PDF 别名先归一，再匹配词表
        compact = compact.replace("大学本科", "本科").replace("大专", "专科");
        compact = compact.replaceAll("本\\s*科", "本科");
        compact = compact.replaceAll("专\\s*科", "专科");
        for (String edu : voc().educations()) {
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
        // OCR 常把「硕士研究生」拆成「硕士」+「研究生」两段
        if (compact.contains("硕士") && compact.contains("研究生") && !compact.contains("博士")) {
            return "硕士研究生";
        }
        if (compact.contains("博士") && compact.contains("研究生")) {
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
            || line.contains("一般项目人数")
            || (line.contains("项目组主要成员情况") && !hasValidMemberLineHead(line, false));
    }

    private static boolean isMemberHeaderLine(String line) {
        return line.contains("姓名") && line.contains("性别") && line.contains("学历");
    }

    private static RpmProjectMemberBo parsePdfMemberLine(String line) {
        Matcher m = voc().pdfMemberLinePattern().matcher(line);
        if (!m.matches()) {
            return null;
        }
        RpmProjectMemberBo row = new RpmProjectMemberBo();
        row.setName(StringUtils.trim(m.group(1)));
        row.setGender(m.group(2));
        row.setAge(Integer.parseInt(m.group(3)));
        row.setEducation(StringUtils.trim(m.group(4)));
        String role = m.group(6);
        row.setProjectRole(normalizeProjectRole(role));
        TailParse parsed = parseMajorTitlePosition(StringUtils.trim(m.group(5)));
        row.setMajor(sanitizeMajorValue(parsed.major()));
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
        Matcher head = voc().memberHead().matcher(segment.trim());
        if (!head.matches()) {
            return null;
        }
        RpmProjectMemberBo row = new RpmProjectMemberBo();
        row.setName(StringUtils.trim(head.group(1)));
        row.setGender(head.group(2));
        row.setAge(Integer.parseInt(head.group(3)));
        row.setEducation(StringUtils.trim(head.group(4)));

        String tail = StringUtils.trim(head.group(5));
        String role = popSuffix(tail, voc().projectRoles());
        if (role == null) {
            return null;
        }
        row.setProjectRole(role);
        String body = tail.substring(0, tail.length() - role.length());

        TailParse parsed = parseMajorTitlePosition(body);
        row.setMajor(sanitizeMajorValue(parsed.major()));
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

        for (String pos : voc().positions()) {
            if (rest.endsWith(pos)) {
                position = pos;
                rest = rest.substring(0, rest.length() - pos.length());
                break;
            }
        }
        if (rest.endsWith("技术员") && endsWithEngineerTitle(rest.substring(0, rest.length() - "技术员".length()))) {
            position = "技术员";
            rest = rest.substring(0, rest.length() - "技术员".length());
        } else if (rest.endsWith("技术员")) {
            String major = StringUtils.trim(rest.substring(0, rest.length() - "技术员".length()));
            if (StringUtils.isNotBlank(major) && !endsWithEngineerTitle(major)) {
                return new TailParse(major, null, "技术员");
            }
        }

        for (String title : voc().titles()) {
            if ("技术员".equals(title)) {
                continue;
            }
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
