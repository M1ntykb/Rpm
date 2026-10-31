package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.domain.RpmApplyRule;
import org.dromara.rpm.domain.RpmApplyRuleCategory;
import org.dromara.rpm.domain.RpmApplyRuleStage;
import org.dromara.rpm.domain.bo.RpmApplyRuleBo;
import org.dromara.rpm.domain.vo.RpmApplyRuleVo;
import org.dromara.rpm.mapper.RpmApplyRuleCategoryMapper;
import org.dromara.rpm.mapper.RpmApplyRuleMapper;
import org.dromara.rpm.mapper.RpmApplyRuleStageMapper;
import org.dromara.rpm.service.IRpmApplyRuleService;
import org.dromara.rpm.service.support.RpmApplyConfigErrorMessages;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RequiredArgsConstructor
@Service
@DS("slave")
public class RpmApplyRuleServiceImpl implements IRpmApplyRuleService {
    private static final Set<String> CHECK_TYPES = Set.of("REQUIRED", "MIN", "MAX", "RANGE", "REGEX", "ENUM", "MATERIAL_REQUIRED");
    private final RpmApplyRuleMapper ruleMapper;
    private final RpmApplyRuleCategoryMapper ruleCategoryMapper;
    private final RpmApplyRuleStageMapper ruleStageMapper;

    @Override
    public TableDataInfo<RpmApplyRuleVo> queryPageList(RpmApplyRuleBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<RpmApplyRule> lqw = buildQueryWrapper(bo);
        Page<RpmApplyRuleVo> page = ruleMapper.selectVoPage(pageQuery.build(), lqw);
        attachRelations(page.getRecords());
        return TableDataInfo.build(page);
    }

    @Override
    public RpmApplyRuleVo queryById(Long ruleId) {
        RpmApplyRuleVo vo = ruleMapper.selectVoById(ruleId);
        if (vo != null) {
            attachRelations(List.of(vo));
        }
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean insertByBo(RpmApplyRuleBo bo) {
        validBoBeforeSave(bo, null);
        RpmApplyRule add = applyRuleFromBo(bo);
        add.setProjectCategory(null);
        add.setApplyStage(null);
        if (StringUtils.isBlank(add.getStatus())) {
            add.setStatus("0");
        }
        if (add.getSortOrder() == null) {
            add.setSortOrder(0);
        }
        boolean ok = ruleMapper.insert(add) > 0;
        if (ok) {
            saveRelations(add.getRuleId(), bo.getProjectCategories(), bo.getApplyStages());
        }
        return ok;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateByBo(RpmApplyRuleBo bo) {
        RpmApplyRule exist = ruleMapper.selectByIdForUpdate(bo.getRuleId());
        if (exist == null) {
            throw RpmApplyConfigErrorMessages.ruleNotFound();
        }
        validBoBeforeSave(bo, exist.getRuleId());
        RpmApplyRule update = applyRuleFromBo(bo);
        update.setProjectCategory(null);
        update.setApplyStage(null);
        boolean ok = ruleMapper.updateById(update) > 0;
        if (ok) {
            saveRelations(update.getRuleId(), bo.getProjectCategories(), bo.getApplyStages());
        }
        return ok;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteWithValidByIds(Collection<Long> ids, boolean isValid) {
        for (Long ruleId : ids) {
            ruleCategoryMapper.delete(Wrappers.<RpmApplyRuleCategory>lambdaQuery().eq(RpmApplyRuleCategory::getRuleId, ruleId));
            ruleStageMapper.delete(Wrappers.<RpmApplyRuleStage>lambdaQuery().eq(RpmApplyRuleStage::getRuleId, ruleId));
        }
        return ruleMapper.deleteByIds(ids) > 0;
    }

    private static RpmApplyRule applyRuleFromBo(RpmApplyRuleBo bo) {
        RpmApplyRule e = new RpmApplyRule();
        e.setRuleId(bo.getRuleId());
        e.setRuleCode(bo.getRuleCode());
        e.setRuleName(bo.getRuleName());
        e.setFieldCode(bo.getFieldCode());
        e.setCheckType(bo.getCheckType());
        e.setCheckExpr(bo.getCheckExpr());
        e.setErrorMessage(bo.getErrorMessage());
        e.setSortOrder(bo.getSortOrder());
        e.setStatus(bo.getStatus());
        e.setRemark(bo.getRemark());
        // 安全：审计字段禁止由请求体写入，交由 MetaObjectHandler 自动填充，防审计记录伪造
        return e;
    }

    private LambdaQueryWrapper<RpmApplyRule> buildQueryWrapper(RpmApplyRuleBo bo) {
        LambdaQueryWrapper<RpmApplyRule> lqw = Wrappers.lambdaQuery();
        lqw.like(StringUtils.isNotBlank(bo.getRuleName()), RpmApplyRule::getRuleName, bo.getRuleName());
        lqw.like(StringUtils.isNotBlank(bo.getRuleCode()), RpmApplyRule::getRuleCode, bo.getRuleCode());
        lqw.eq(StringUtils.isNotBlank(bo.getStatusEq()), RpmApplyRule::getStatus, bo.getStatusEq());
        // 安全：inSql 字符串拼接存在 SQL 注入风险，统一改为 apply + {0} 占位符（走 PreparedStatement 参数绑定）
        if (StringUtils.isNotBlank(bo.getProjectCategoryEq())) {
            lqw.apply("rule_id IN (select rule_id from rpm_apply_rule_category where project_category = {0})", bo.getProjectCategoryEq());
        }
        if (StringUtils.isNotBlank(bo.getApplyStageEq())) {
            lqw.apply("rule_id IN (select rule_id from rpm_apply_rule_stage where apply_stage = {0})", bo.getApplyStageEq());
        }
        lqw.orderByAsc(RpmApplyRule::getSortOrder).orderByDesc(RpmApplyRule::getRuleId);
        return lqw;
    }

    private void validBoBeforeSave(RpmApplyRuleBo bo, Long excludeRuleId) {
        if (StringUtils.isNotBlank(bo.getCheckType())) {
            String t = bo.getCheckType().toUpperCase();
            if (!CHECK_TYPES.contains(t)) {
                throw RpmApplyConfigErrorMessages.ruleCheckTypeInvalid();
            }
            bo.setCheckType(t);
            if ("MATERIAL_REQUIRED".equals(t)
                && (bo.getCheckExpr() == null || !bo.getCheckExpr().matches("[A-Z][A-Z0-9_]{0,63}"))) {
                throw new ServiceException("必需材料规则请填写有效材料类型编码，例如 TASK_BOOK");
            }
        }
        Set<String> cats = normalizeCategories(bo.getProjectCategories());
        if (cats.isEmpty()) {
            throw RpmApplyConfigErrorMessages.ruleCategoryRequired();
        }
        bo.setProjectCategories(new ArrayList<>(cats));
        Set<String> stages = normalizeStages(bo.getApplyStages());
        if (stages.isEmpty()) {
            throw RpmApplyConfigErrorMessages.ruleStageRequired();
        }
        bo.setApplyStages(new ArrayList<>(stages));
        if (StringUtils.isNotBlank(bo.getRuleCode())) {
            long cnt = ruleMapper.selectCount(Wrappers.<RpmApplyRule>lambdaQuery()
                .eq(RpmApplyRule::getRuleCode, bo.getRuleCode())
                .ne(excludeRuleId != null, RpmApplyRule::getRuleId, excludeRuleId));
            if (cnt > 0) {
                throw RpmApplyConfigErrorMessages.ruleCodeDuplicate(bo.getRuleCode());
            }
        }
    }

    private Set<String> normalizeCategories(List<String> categories) {
        LinkedHashSet<String> set = new LinkedHashSet<>();
        if (categories == null) {
            return set;
        }
        for (String c : categories) {
            if (StringUtils.isBlank(c)) {
                continue;
            }
            String up = c.trim().toUpperCase();
            if (!"A".equals(up) && !"B".equals(up) && !"C".equals(up) && !"O".equals(up)) {
                throw RpmApplyConfigErrorMessages.ruleCategoryInvalid();
            }
            set.add(up);
        }
        return set;
    }

    private Set<String> normalizeStages(List<String> stages) {
        LinkedHashSet<String> set = new LinkedHashSet<>();
        if (stages == null) {
            return set;
        }
        for (String s : stages) {
            if (StringUtils.isBlank(s)) {
                continue;
            }
            String v = s.trim();
            if (!"1".equals(v) && !"2".equals(v)) {
                throw RpmApplyConfigErrorMessages.ruleStageInvalid();
            }
            set.add(v);
        }
        return set;
    }

    private void saveRelations(Long ruleId, List<String> categories, List<String> stages) {
        String tenantId = LoginHelper.getTenantId();
        ruleCategoryMapper.delete(Wrappers.<RpmApplyRuleCategory>lambdaQuery().eq(RpmApplyRuleCategory::getRuleId, ruleId));
        ruleStageMapper.delete(Wrappers.<RpmApplyRuleStage>lambdaQuery().eq(RpmApplyRuleStage::getRuleId, ruleId));
        for (String c : categories) {
            RpmApplyRuleCategory rel = new RpmApplyRuleCategory();
            rel.setRuleId(ruleId);
            rel.setTenantId(tenantId);
            rel.setProjectCategory(c);
            ruleCategoryMapper.insert(rel);
        }
        for (String s : stages) {
            RpmApplyRuleStage rel = new RpmApplyRuleStage();
            rel.setRuleId(ruleId);
            rel.setTenantId(tenantId);
            rel.setApplyStage(s);
            ruleStageMapper.insert(rel);
        }
    }

    private void attachRelations(List<RpmApplyRuleVo> rules) {
        if (rules == null || rules.isEmpty()) {
            return;
        }
        List<Long> ids = rules.stream().map(RpmApplyRuleVo::getRuleId).toList();
        Map<Long, List<String>> catMap = new HashMap<>();
        List<RpmApplyRuleCategory> cats = ruleCategoryMapper.selectList(Wrappers.<RpmApplyRuleCategory>lambdaQuery().in(RpmApplyRuleCategory::getRuleId, ids));
        for (RpmApplyRuleCategory c : cats) {
            catMap.computeIfAbsent(c.getRuleId(), k -> new ArrayList<>()).add(c.getProjectCategory());
        }
        Map<Long, List<String>> stageMap = new HashMap<>();
        List<RpmApplyRuleStage> stages = ruleStageMapper.selectList(Wrappers.<RpmApplyRuleStage>lambdaQuery().in(RpmApplyRuleStage::getRuleId, ids));
        for (RpmApplyRuleStage s : stages) {
            stageMap.computeIfAbsent(s.getRuleId(), k -> new ArrayList<>()).add(s.getApplyStage());
        }
        for (RpmApplyRuleVo vo : rules) {
            vo.setProjectCategories(catMap.getOrDefault(vo.getRuleId(), new ArrayList<>()));
            vo.setApplyStages(stageMap.getOrDefault(vo.getRuleId(), new ArrayList<>()));
        }
    }
}
