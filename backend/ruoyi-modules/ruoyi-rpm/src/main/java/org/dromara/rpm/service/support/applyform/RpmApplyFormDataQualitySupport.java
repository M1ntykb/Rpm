package org.dromara.rpm.service.support.applyform;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.DateUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectStatusLog;
import org.dromara.rpm.domain.vo.RpmApplyFormAccuracyStatsVo;
import org.dromara.rpm.domain.vo.RpmApplyFormBudgetLineVo;
import org.dromara.rpm.domain.vo.RpmApplyFormMemberVo;
import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;
import org.dromara.rpm.mapper.RpmProjectStatusLogMapper;
import org.dromara.rpm.service.RpmProjectStatusLogService;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 申报表识别回填的来源标记、人工修订履历与准确率统计（业务优化 5.9）。
 * <p>履历写入 {@code rpm_project_status_log}：{@code APPLY_FORM_OCR} 为识别原文，
 * {@code APPLY_FORM_REVISION} 为相对原文的人工修订。{@code before/after_value} 列仅 100 字，
 * 长文本以指纹（前缀 + SHA-256）落库，比较时使用同一指纹函数。
 */
@Component
@RequiredArgsConstructor
public class RpmApplyFormDataQualitySupport {

    public static final String CHANGE_TYPE_OCR = "APPLY_FORM_OCR";
    public static final String CHANGE_TYPE_REVISION = "APPLY_FORM_REVISION";

    static final Set<String> SCALAR_FIELDS = Set.of(
        "projectName", "reportingUnit", "applyFillDate", "planStartDate", "planEndDate",
        "totalBudgetWan", "appliedBudgetWan", "backgroundNecessity", "researchFoundation",
        "progressPlan", "expectedTarget", "researchSummary", "innovationPoints",
        "technicalRoute", "expectedBenefits"
    );

    private static final BigDecimal WAN = new BigDecimal("10000");

    private final RpmProjectStatusLogService statusLogService;
    private final RpmProjectStatusLogMapper statusLogMapper;

    public void recordApplied(RpmProject project, Collection<String> selectedFields,
                              Map<String, String> ocrValues, boolean viaOcr) {
        if (project == null || selectedFields == null || selectedFields.isEmpty()) {
            return;
        }
        Map<String, String> values = ocrValues == null ? Map.of() : ocrValues;
        Long uid = currentUserId();
        Date now = new Date();
        String reason = viaOcr ? "申报表 OCR 识别回填" : "申报表解析回填";
        for (String field : selectedFields) {
            if (StringUtils.isBlank(field)) {
                continue;
            }
            String raw = values.get(field);
            if (StringUtils.isBlank(raw)) {
                continue;
            }
            statusLogService.save(project, CHANGE_TYPE_OCR, field, null, fingerprint(raw), reason, uid, now);
        }
    }

    public void recordRevisions(RpmProject project) {
        if (project == null || project.getProjectId() == null) {
            return;
        }
        List<RpmProjectStatusLog> logs = statusLogMapper.selectList(
            Wrappers.<RpmProjectStatusLog>lambdaQuery()
                .eq(RpmProjectStatusLog::getProjectId, project.getProjectId())
                .in(RpmProjectStatusLog::getChangeType, List.of(CHANGE_TYPE_OCR, CHANGE_TYPE_REVISION))
                .orderByDesc(RpmProjectStatusLog::getOperateTime)
                .orderByDesc(RpmProjectStatusLog::getLogId));
        if (logs == null || logs.isEmpty()) {
            return;
        }
        Map<String, RpmProjectStatusLog> latestByField = new LinkedHashMap<>();
        for (RpmProjectStatusLog log : logs) {
            if (StringUtils.isBlank(log.getFieldCode()) || !SCALAR_FIELDS.contains(log.getFieldCode())) {
                continue;
            }
            latestByField.putIfAbsent(log.getFieldCode(), log);
        }
        if (latestByField.isEmpty()) {
            return;
        }
        Map<String, String> current = snapshotFromProject(project);
        Long uid = currentUserId();
        Date now = new Date();
        for (Map.Entry<String, RpmProjectStatusLog> e : latestByField.entrySet()) {
            String field = e.getKey();
            String actual = fingerprint(current.getOrDefault(field, ""));
            String recorded = StringUtils.blankToDefault(e.getValue().getAfterValue(), "");
            if (StringUtils.equals(recorded, actual)) {
                continue;
            }
            statusLogService.save(project, CHANGE_TYPE_REVISION, field, recorded, actual,
                "人工修订申报表识别字段", uid, now);
        }
    }

    public RpmApplyFormAccuracyStatsVo accuracyStats(RpmProject project, RpmApplyFormParseVo latestParseVo) {
        RpmApplyFormAccuracyStatsVo vo = new RpmApplyFormAccuracyStatsVo();
        if (project == null || project.getProjectId() == null) {
            return vo;
        }
        vo.setProjectId(project.getProjectId());
        List<RpmProjectStatusLog> logs = statusLogMapper.selectList(
            Wrappers.<RpmProjectStatusLog>lambdaQuery()
                .eq(RpmProjectStatusLog::getProjectId, project.getProjectId())
                .in(RpmProjectStatusLog::getChangeType, List.of(CHANGE_TYPE_OCR, CHANGE_TYPE_REVISION))
                .orderByAsc(RpmProjectStatusLog::getOperateTime)
                .orderByAsc(RpmProjectStatusLog::getLogId));
        Map<String, String> originalOcr = new LinkedHashMap<>();
        if (logs != null) {
            for (RpmProjectStatusLog log : logs) {
                if (!CHANGE_TYPE_OCR.equals(log.getChangeType()) || StringUtils.isBlank(log.getFieldCode())) {
                    continue;
                }
                originalOcr.put(log.getFieldCode(), StringUtils.blankToDefault(log.getAfterValue(), ""));
            }
        }
        int applied = originalOcr.size();
        vo.setAppliedFieldCount(applied);
        if (latestParseVo != null) {
            vo.setViaOcr(StringUtils.isNotBlank(latestParseVo.getOcrEngine())
                || (latestParseVo.getReviewFields() != null && !latestParseVo.getReviewFields().isEmpty()));
            vo.setReviewFieldCount(latestParseVo.getReviewFields() == null ? 0 : latestParseVo.getReviewFields().size());
        }
        if (applied == 0) {
            vo.setRevisedFieldCount(0);
            vo.setUnrevisedFieldCount(0);
            return vo;
        }
        Map<String, String> current = snapshotFromProject(project);
        int revised = 0;
        for (Map.Entry<String, String> e : originalOcr.entrySet()) {
            if (!SCALAR_FIELDS.contains(e.getKey())) {
                continue;
            }
            String actual = fingerprint(current.getOrDefault(e.getKey(), ""));
            if (!StringUtils.equals(e.getValue(), actual)) {
                revised++;
            }
        }
        int comparable = (int) originalOcr.keySet().stream().filter(SCALAR_FIELDS::contains).count();
        int nonScalar = applied - comparable;
        vo.setRevisedFieldCount(revised);
        vo.setUnrevisedFieldCount(Math.max(0, applied - revised - nonScalar) + nonScalar);
        if (applied > 0) {
            vo.setAccuracyRate(BigDecimal.valueOf(vo.getUnrevisedFieldCount())
                .divide(BigDecimal.valueOf(applied), 4, RoundingMode.HALF_UP));
        }
        return vo;
    }

    public static Map<String, String> snapshotFromParseVo(RpmApplyFormParseVo vo, Collection<String> fields) {
        Map<String, String> out = new LinkedHashMap<>();
        if (vo == null || fields == null) {
            return out;
        }
        for (String field : fields) {
            String v = parseVoField(vo, field);
            if (StringUtils.isNotBlank(v)) {
                out.put(field, v);
            }
        }
        return out;
    }

    public static Map<String, String> snapshotFromProject(RpmProject project) {
        Map<String, String> out = new LinkedHashMap<>();
        if (project == null) {
            return out;
        }
        put(out, "projectName", project.getProjectName());
        put(out, "reportingUnit", project.getReportingUnit());
        put(out, "applyFillDate", formatDate(project.getApplyFillDate()));
        put(out, "planStartDate", formatDate(project.getPlanStartDate()));
        put(out, "planEndDate", formatDate(project.getPlanEndDate()));
        put(out, "totalBudgetWan", yuanToWan(project.getTotalBudgetAmount()));
        put(out, "appliedBudgetWan", yuanToWan(project.getAppliedBudgetAmount()));
        put(out, "backgroundNecessity", project.getBackgroundNecessity());
        put(out, "researchFoundation", project.getResearchFoundation());
        put(out, "progressPlan", project.getProgressPlan());
        put(out, "expectedTarget", project.getExpectedTarget());
        put(out, "researchSummary", project.getResearchSummary());
        put(out, "innovationPoints", project.getInnovationPoints());
        put(out, "technicalRoute", project.getTechnicalRoute());
        put(out, "expectedBenefits", project.getExpectedBenefits());
        return out;
    }

    public static String fingerprint(String raw) {
        String n = normalize(raw);
        if (n.length() <= 100) {
            return n;
        }
        String hash = sha256Hex16(n);
        int keep = 100 - 1 - hash.length();
        return n.substring(0, keep) + "#" + hash;
    }

    public static String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.trim().replaceAll("\\s+", " ");
    }

    private static String parseVoField(RpmApplyFormParseVo vo, String field) {
        return switch (field) {
            case "projectName" -> vo.getProjectName();
            case "reportingUnit" -> vo.getReportingUnit();
            case "applyFillDate" -> vo.getApplyFillDate();
            case "leaderName" -> vo.getLeaderName();
            case "planStartDate" -> vo.getPlanStartDate();
            case "planEndDate" -> vo.getPlanEndDate();
            case "totalBudgetWan" -> decimalPlain(vo.getTotalBudgetWan());
            case "appliedBudgetWan" -> decimalPlain(vo.getAppliedBudgetWan());
            case "backgroundNecessity" -> vo.getBackgroundNecessity();
            case "researchFoundation" -> vo.getResearchFoundation();
            case "progressPlan" -> vo.getProgressPlan();
            case "expectedTarget" -> vo.getExpectedTarget();
            case "researchSummary" -> vo.getResearchSummary();
            case "innovationPoints" -> vo.getInnovationPoints();
            case "technicalRoute" -> vo.getTechnicalRoute();
            case "expectedBenefits" -> vo.getExpectedBenefits();
            case "memberList" -> memberDigest(vo.getMemberList());
            case "budgetLines" -> budgetDigest(vo.getBudgetLines());
            default -> null;
        };
    }

    private static String memberDigest(List<RpmApplyFormMemberVo> list) {
        if (list == null || list.isEmpty()) {
            return "";
        }
        return list.stream()
            .map(m -> StringUtils.blankToDefault(m.getName(), ""))
            .collect(Collectors.joining(","));
    }

    private static String budgetDigest(List<RpmApplyFormBudgetLineVo> list) {
        if (list == null || list.isEmpty()) {
            return "";
        }
        return list.stream()
            .map(l -> StringUtils.blankToDefault(l.getSubjectCode(), "") + ":" + decimalPlain(l.getAmountWan()))
            .collect(Collectors.joining(","));
    }

    private static void put(Map<String, String> out, String key, String value) {
        out.put(key, value == null ? "" : value);
    }

    private static String formatDate(Date date) {
        return date == null ? "" : DateUtils.formatDate(date);
    }

    private static String yuanToWan(BigDecimal yuan) {
        if (yuan == null) {
            return "";
        }
        return decimalPlain(yuan.divide(WAN, 6, RoundingMode.HALF_UP));
    }

    private static String decimalPlain(BigDecimal n) {
        if (n == null) {
            return "";
        }
        return n.stripTrailingZeros().toPlainString();
    }

    private static String sha256Hex16(String s) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(s.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(16);
            for (int i = 0; i < 8; i++) {
                sb.append(String.format("%02x", digest[i]));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            return Integer.toHexString(s.hashCode());
        }
    }

    private static Long currentUserId() {
        try {
            return LoginHelper.getUserId();
        } catch (Exception ignored) {
            return null;
        }
    }
}
