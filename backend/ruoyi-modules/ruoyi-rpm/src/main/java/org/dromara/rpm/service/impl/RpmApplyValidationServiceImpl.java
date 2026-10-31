package org.dromara.rpm.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.domain.RpmApplyPlan;
import org.dromara.rpm.domain.RpmApplyRule;
import org.dromara.rpm.domain.RpmApplyValidateLog;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectApply;
import org.dromara.rpm.mapper.RpmApplyPlanMapper;
import org.dromara.rpm.mapper.RpmApplyRuleMapper;
import org.dromara.rpm.mapper.RpmApplyValidateLogMapper;
import org.dromara.rpm.mapper.RpmProjectApplyMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.domain.constant.RpmPlanPurpose;
import org.dromara.rpm.domain.constant.RpmProjectKind;
import org.dromara.rpm.service.IRpmApplyValidationService;
import org.dromara.rpm.service.support.RpmApplyConfigErrorMessages;
import org.dromara.rpm.service.support.RpmApprovalErrorMessages;
import org.dromara.rpm.service.support.RpmApplyMaterialSupport;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * 申报校验
 */
@RequiredArgsConstructor
@Service
@DS("slave")
public class RpmApplyValidationServiceImpl implements IRpmApplyValidationService {

    private static final String STAGE_PRE = "1";
    private static final String STAGE_FORMAL = "2";

    private final RpmProjectApplyMapper projectApplyMapper;
    private final RpmApplyPlanMapper applyPlanMapper;
    private final RpmApplyRuleMapper applyRuleMapper;
    private final RpmApplyValidateLogMapper validateLogMapper;
    private final RpmProjectMapper projectMapper;
    private final RpmApplyMaterialSupport materialSupport;

    @Override
    public List<Map<String, String>> preview(RpmProject project, String applyStage) {
        if (!STAGE_PRE.equals(applyStage) && !STAGE_FORMAL.equals(applyStage)) {
            throw new ServiceException("申报阶段必须为预申报或正式申报");
        }
        List<Map<String, String>> fails = new ArrayList<>();
        RpmProjectApply pa = projectApplyMapper.selectOne(
            Wrappers.<RpmProjectApply>lambdaQuery().eq(RpmProjectApply::getProjectId, project.getProjectId()));
        RpmApplyPlan plan = pa == null ? null : applyPlanMapper.selectById(pa.getPlanId());
        if (pa == null) {
            addFail(fails, "PLAN_NOT_SELECTED", "未关联申报计划");
        } else if (plan == null) {
            addFail(fails, "PLAN_MISSING", "申报计划不存在");
        } else {
            validatePlanPurposeForNewApply(plan, project, fails);
            validatePlanWindow(plan, project, applyStage, STAGE_PRE.equals(applyStage), true, fails);
            validateBudgetLimits(plan, project, fails);
        }
        // 即使计划未选，也一次返回已配置的字段/材料问题。
        validateRules(project, applyStage, fails);
        if (STAGE_FORMAL.equals(applyStage)) {
            fails.addAll(materialSupport.formalFailures(project));
        }
        return fails;
    }

    @Override
    public RpmProjectApply validatePreApply(RpmProject project) {
        return validate(project, STAGE_PRE, true);
    }

    @Override
    public RpmProjectApply validateFormalApply(RpmProject project) {
        return validate(project, STAGE_FORMAL, false);
    }

    private RpmProjectApply validate(RpmProject project, String applyStage, boolean preSubmit) {
        RpmProjectApply pa = projectApplyMapper.selectOne(
            Wrappers.<RpmProjectApply>lambdaQuery().eq(RpmProjectApply::getProjectId, project.getProjectId()));
        if (pa == null) {
            saveLog(project, applyStage, "1", 1, null, "未关联申报计划");
            throw RpmApplyConfigErrorMessages.validationPlanNotSelected();
        }
        RpmApplyPlan plan = applyPlanMapper.selectById(pa.getPlanId());
        if (plan == null) {
            saveLog(project, applyStage, "1", 1, null, "申报计划不存在");
            throw RpmApplyConfigErrorMessages.validationPlanMissing();
        }

        List<Map<String, String>> fails = new ArrayList<>();
        validatePlanPurposeForNewApply(plan, project, fails);
        validatePlanWindow(plan, project, applyStage, preSubmit, true, fails);
        validateBudgetLimits(plan, project, fails);
        validateRules(project, applyStage, fails);

        if (!fails.isEmpty()) {
            String detail = JsonUtils.toJsonString(fails);
            saveLog(project, applyStage, "1", fails.size(), detail, null);
            String msg = fails.stream().map(m -> m.get("message")).filter(Objects::nonNull).findFirst().orElse("申报校验未通过");
            throw RpmApplyConfigErrorMessages.validationFailed(msg, fails.size());
        }
        saveLog(project, applyStage, "0", 0, "[]", null);
        return pa;
    }

    @Override
    public void validateUpgradePlan(RpmApplyPlan plan, RpmProject project, String toCategory) {
        validateUpgradePlan(plan, project, toCategory, true);
    }

    @Override
    public void validateUpgradePlan(RpmApplyPlan plan, RpmProject project, String toCategory, boolean requireOpenWindow) {
        if (plan == null) {
            throw RpmApplyConfigErrorMessages.validationPlanMissing();
        }
        if (!RpmPlanPurpose.UPGRADE.equalsIgnoreCase(RpmPlanPurpose.normalize(plan.getPlanPurpose()))) {
            throw RpmApprovalErrorMessages.upgradePlanPurposeInvalid();
        }
        if (StringUtils.isNotBlank(plan.getProjectCategory())
            && StringUtils.isNotBlank(toCategory)
            && !plan.getProjectCategory().equalsIgnoreCase(toCategory)) {
            throw RpmApprovalErrorMessages.upgradeCategoryMismatch();
        }
        List<Map<String, String>> fails = new ArrayList<>();
        // 提交：完整窗口；办结：不因计划截止/关闭失败，仍保留预算等不变量
        if (requireOpenWindow) {
            validatePlanWindow(plan, project, STAGE_FORMAL, false, false, fails);
        }
        validateBudgetLimits(plan, project, fails);
        if (!fails.isEmpty()) {
            String msg = fails.stream().map(m -> m.get("message")).filter(Objects::nonNull).findFirst().orElse("升级计划校验未通过");
            throw RpmApplyConfigErrorMessages.validationFailed(msg, fails.size());
        }
    }

    private void validatePlanPurposeForNewApply(RpmApplyPlan plan, RpmProject project, List<Map<String, String>> fails) {
        String purpose = RpmPlanPurpose.normalize(plan.getPlanPurpose());
        String kind = RpmProjectKind.normalize(project.getProjectKind());
        if (RpmPlanPurpose.UPGRADE.equals(purpose)) {
            addFail(fails, "PLAN_PURPOSE", "升级窗口不能用于新项目申报，请走升类申报");
            return;
        }
        if (RpmProjectKind.OPEN_TOPIC.equals(kind) && !RpmPlanPurpose.OPEN_TOPIC.equals(purpose)) {
            addFail(fails, "PLAN_PURPOSE", "开放性课题须选择对应申报计划");
            return;
        }
        if (RpmProjectKind.COOP_RD.equals(kind) && !RpmPlanPurpose.COOP_RD.equals(purpose)) {
            addFail(fails, "PLAN_PURPOSE", "合作研发须选择对应申报计划");
            return;
        }
        if (RpmProjectKind.isStandard(kind) && !RpmPlanPurpose.NEW_APPLY.equals(purpose)) {
            addFail(fails, "PLAN_PURPOSE", "标准项目新报须选择新报窗口");
        }
    }

    private void validatePlanWindow(RpmApplyPlan plan, RpmProject project, String applyStage,
                                    boolean preSubmit, boolean matchProjectCategory, List<Map<String, String>> fails) {
        Date now = new Date();
        String ps = plan.getPlanStatus();
        if ("2".equals(ps)) {
            addFail(fails, "PLAN_CLOSED", "申报计划已截止");
        } else if ("3".equals(ps)) {
            addFail(fails, "PLAN_DISABLED", "申报计划已停用");
        } else if (!"1".equals(ps)) {
            addFail(fails, "PLAN_STATUS", "申报计划不是已发布状态，不允许提交");
        }
        if (plan.getApplyStartTime() != null && now.before(plan.getApplyStartTime())) {
            addFail(fails, "PLAN_NOT_START", "当前不在申报窗口内：尚未到申报开始时间");
        }
        if (plan.getApplyEndTime() != null && now.after(plan.getApplyEndTime())) {
            addFail(fails, "PLAN_ENDED", "当前不在申报窗口内：已超过申报截止时间");
        }
        if (matchProjectCategory
            && StringUtils.isNotBlank(plan.getProjectCategory())
            && StringUtils.isNotBlank(project.getProjectCategory())
            && !plan.getProjectCategory().equalsIgnoreCase(project.getProjectCategory())) {
            addFail(fails, "CATEGORY_MISMATCH", "项目类别与申报计划不匹配");
        }
        if (plan.getUndertakingDeptId() != null && project.getUndertakingDeptId() != null
            && !plan.getUndertakingDeptId().equals(project.getUndertakingDeptId())) {
            addFail(fails, "DEPT_MISMATCH", "承担部门不在本申报计划范围内");
        }
        if (preSubmit && "N".equalsIgnoreCase(StringUtils.blankToDefault(plan.getCanPreApply(), "Y"))) {
            addFail(fails, "PRE_NOT_ALLOWED", "本申报计划不允许预申报");
        }
        if (!preSubmit && "N".equalsIgnoreCase(StringUtils.blankToDefault(plan.getCanFormalApply(), "Y"))) {
            addFail(fails, "FORMAL_NOT_ALLOWED", "本申报计划不允许正式申报");
        }
    }

    private void validateBudgetLimits(RpmApplyPlan plan, RpmProject project, List<Map<String, String>> fails) {
        BigDecimal budget = project.getTotalBudgetAmount() == null ? BigDecimal.ZERO : project.getTotalBudgetAmount();
        if (plan.getSingleBudgetLimit() != null && budget.compareTo(plan.getSingleBudgetLimit()) > 0) {
            addFail(fails, "SINGLE_BUDGET", "项目预算超过计划单项目上限");
        }
        if (plan.getAnnualBudgetLimit() != null) {
            // 合计须叠入当前校验项目的有效预算（升类目标快照），避免只按库内旧值漏算
            BigDecimal sum = sumBudgetOnPlan(plan.getPlanId(), project);
            if (sum.compareTo(plan.getAnnualBudgetLimit()) > 0) {
                addFail(fails, "ANNUAL_BUDGET", "本计划关联项目预算合计已超过计划年度总预算上限");
            }
        }
    }

    /**
     * 本计划下关联项目预算合计；若传入 effectiveProject，则用其目标预算替换/补入同 projectId 行。
     */
    private BigDecimal sumBudgetOnPlan(Long planId, RpmProject effectiveProject) {
        List<RpmProjectApply> applies = projectApplyMapper.selectList(
            Wrappers.<RpmProjectApply>lambdaQuery().eq(RpmProjectApply::getPlanId, planId));
        BigDecimal sum = BigDecimal.ZERO;
        Long effectiveId = effectiveProject == null ? null : effectiveProject.getProjectId();
        boolean effectiveCounted = false;
        for (RpmProjectApply pa : applies) {
            if (pa.getProjectId() == null) {
                continue;
            }
            if (effectiveId != null && effectiveId.equals(pa.getProjectId())) {
                BigDecimal b = effectiveProject.getTotalBudgetAmount() == null
                    ? BigDecimal.ZERO : effectiveProject.getTotalBudgetAmount();
                sum = sum.add(b);
                effectiveCounted = true;
                continue;
            }
            RpmProject p = projectMapper.selectById(pa.getProjectId());
            if (p != null && p.getTotalBudgetAmount() != null) {
                sum = sum.add(p.getTotalBudgetAmount());
            }
        }
        // 升类目标项目通常尚未挂到升级计划的 project_apply：补入有效预算
        if (effectiveProject != null && !effectiveCounted) {
            BigDecimal b = effectiveProject.getTotalBudgetAmount() == null
                ? BigDecimal.ZERO : effectiveProject.getTotalBudgetAmount();
            sum = sum.add(b);
        }
        return sum;
    }

    private void validateRules(RpmProject project, String applyStage, List<Map<String, String>> fails) {
        String tenantId = StringUtils.isNotBlank(project.getTenantId()) ? project.getTenantId() : LoginHelper.getTenantId();
        List<RpmApplyRule> rules = applyRuleMapper.selectList(
            Wrappers.<RpmApplyRule>lambdaQuery()
                .eq(RpmApplyRule::getTenantId, tenantId)
                .apply("rule_id IN (select rule_id from rpm_apply_rule_category where project_category = {0})", project.getProjectCategory())
                .apply("rule_id IN (select rule_id from rpm_apply_rule_stage where apply_stage = {0})", applyStage)
                .eq(RpmApplyRule::getStatus, "0")
                .orderByAsc(RpmApplyRule::getSortOrder)
                .orderByAsc(RpmApplyRule::getRuleId));
        for (RpmApplyRule rule : rules) {
            if (!checkOneRule(project, rule)) {
                Map<String, String> m = new HashMap<>(4);
                m.put("ruleCode", rule.getRuleCode());
                m.put("fieldCode", "MATERIAL_REQUIRED".equals(rule.getCheckType()) ? "material:" + rule.getCheckExpr() : rule.getFieldCode());
                m.put("message", rule.getErrorMessage());
                fails.add(m);
            }
        }
    }

    private boolean checkOneRule(RpmProject project, RpmApplyRule rule) {
        if ("MATERIAL_REQUIRED".equalsIgnoreCase(rule.getCheckType())) {
            return materialSupport.hasMaterial(project, rule.getCheckExpr());
        }
        String fieldCamel = toFieldCamel(rule.getFieldCode());
        Object value = BeanUtil.getProperty(project, fieldCamel);
        String type = rule.getCheckType() == null ? "" : rule.getCheckType().trim().toUpperCase();
        String expr = rule.getCheckExpr();

        return switch (type) {
            case "REQUIRED" -> isPresent(value);
            case "MIN" -> compareMin(value, expr);
            case "MAX" -> compareMax(value, expr);
            case "RANGE" -> compareRange(value, expr);
            case "REGEX" -> matchRegex(value, expr);
            case "ENUM" -> matchEnum(value, expr);
            default -> true;
        };
    }

    private boolean isPresent(Object value) {
        if (value == null) {
            return false;
        }
        if (value instanceof String s) {
            return StringUtils.isNotBlank(s);
        }
        if (value instanceof BigDecimal b) {
            return true;
        }
        if (value instanceof Number) {
            return true;
        }
        return true;
    }

    private boolean compareMin(Object value, String expr) {
        if (!isPresent(value)) {
            return false;
        }
        BigDecimal v = toBigDecimal(value);
        if (v == null) {
            return false;
        }
        BigDecimal min = NumberUtil.toBigDecimal(expr);
        return v.compareTo(min) >= 0;
    }

    private boolean compareMax(Object value, String expr) {
        if (!isPresent(value)) {
            return false;
        }
        BigDecimal v = toBigDecimal(value);
        if (v == null) {
            return false;
        }
        BigDecimal max = NumberUtil.toBigDecimal(expr);
        return v.compareTo(max) <= 0;
    }

    private boolean compareRange(Object value, String expr) {
        if (!isPresent(value) || StringUtils.isBlank(expr)) {
            return false;
        }
        String[] parts = expr.split(",");
        if (parts.length != 2) {
            return false;
        }
        BigDecimal v = toBigDecimal(value);
        if (v == null) {
            return false;
        }
        BigDecimal min = NumberUtil.toBigDecimal(parts[0].trim());
        BigDecimal max = NumberUtil.toBigDecimal(parts[1].trim());
        return v.compareTo(min) >= 0 && v.compareTo(max) <= 0;
    }

    private boolean matchRegex(Object value, String expr) {
        if (value == null) {
            return false;
        }
        if (StringUtils.isBlank(expr)) {
            return true;
        }
        return Pattern.matches(expr, String.valueOf(value));
    }

    private boolean matchEnum(Object value, String expr) {
        if (value == null || StringUtils.isBlank(expr)) {
            return false;
        }
        String[] allowed = expr.split(",");
        String v = String.valueOf(value).trim();
        for (String a : allowed) {
            if (a.trim().equals(v)) {
                return true;
            }
        }
        return false;
    }

    private String toFieldCamel(String fieldCode) {
        if (StringUtils.isBlank(fieldCode)) {
            return fieldCode;
        }
        return fieldCode.contains("_") ? StrUtil.toCamelCase(fieldCode) : fieldCode;
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value instanceof BigDecimal b) {
            return b;
        }
        if (value instanceof Number n) {
            return NumberUtil.toBigDecimal(String.valueOf(n));
        }
        if (value instanceof String s && NumberUtil.isNumber(s)) {
            return NumberUtil.toBigDecimal(s);
        }
        return null;
    }

    private void addFail(List<Map<String, String>> fails, String code, String message) {
        Map<String, String> m = new HashMap<>(4);
        m.put("ruleCode", code);
        m.put("fieldCode", switch (code) {
            case "SINGLE_BUDGET", "ANNUAL_BUDGET" -> "totalBudgetAmount";
            case "DEPT_MISMATCH" -> "undertakingDeptId";
            default -> "planId";
        });
        m.put("message", message);
        fails.add(m);
    }

    private void saveLog(RpmProject project, String applyStage, String result, int failCount,
                         String detailJson, String remark) {
        RpmApplyValidateLog log = new RpmApplyValidateLog();
        log.setTenantId(StringUtils.isNotBlank(project.getTenantId()) ? project.getTenantId() : LoginHelper.getTenantId());
        log.setProjectId(project.getProjectId());
        log.setApplyStage(applyStage);
        log.setValidateTime(new Date());
        log.setValidateResult(result);
        log.setFailCount(failCount);
        log.setValidateDetail(detailJson);
        log.setOperatorId(LoginHelper.getUserId());
        log.setRemark(remark);
        validateLogMapper.insert(log);
    }
}
