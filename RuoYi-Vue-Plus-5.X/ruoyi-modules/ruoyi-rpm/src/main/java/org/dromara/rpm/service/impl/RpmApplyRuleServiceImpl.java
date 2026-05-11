package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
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
    private static final Set<String> CHECK_TYPES = Set.of("REQUIRED", "MIN", "MAX", "RANGE", "REGEX", "ENUM");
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
            throw new ServiceException("申报规则不存在");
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
        e.setCreateDept(bo.getCreateDept());
        e.setCreateBy(bo.getCreateBy());
        e.setCreateTime(bo.getCreateTime());
        e.setUpdateBy(bo.getUpdateBy());
        e.setUpdateTime(bo.getUpdateTime());
        return e;
    }

    private LambdaQueryWrapper<RpmApplyRule> buildQueryWrapper(RpmApplyRuleBo bo) {
        LambdaQueryWrapper<RpmApplyRule> lqw = Wrappers.lambdaQuery();
        lqw.like(StringUtils.isNotBlank(bo.getRuleName()), RpmApplyRule::getRuleName, bo.getRuleName());
        lqw.like(StringUtils.isNotBlank(bo.getRuleCode()), RpmApplyRule::getRuleCode, bo.getRuleCode());
        lqw.eq(StringUtils.isNotBlank(bo.getStatusEq()), RpmApplyRule::getStatus, bo.getStatusEq());
        if (StringUtils.isNotBlank(bo.getProjectCategoryEq())) {
            lqw.inSql(RpmApplyRule::getRuleId, "select rule_id from rpm_apply_rule_category where project_category = '" + bo.getProjectCategoryEq() + "'");
        }
        if (StringUtils.isNotBlank(bo.getApplyStageEq())) {
            lqw.inSql(RpmApplyRule::getRuleId, "select rule_id from rpm_apply_rule_stage where apply_stage = '" + bo.getApplyStageEq() + "'");
        }
        lqw.orderByAsc(RpmApplyRule::getSortOrder).orderByDesc(RpmApplyRule::getRuleId);
        return lqw;
    }

    private void validBoBeforeSave(RpmApplyRuleBo bo, Long excludeRuleId) {
        if (StringUtils.isNotBlank(bo.getCheckType())) {
            String t = bo.getCheckType().toUpperCase();
            if (!CHECK_TYPES.contains(t)) {
                throw new ServiceException("校验类型无效，允许：" + CHECK_TYPES);
            }
            bo.setCheckType(t);
        }
        Set<String> cats = normalizeCategories(bo.getProjectCategories());
        if (cats.isEmpty()) {
            throw new ServiceException("项目类别不能为空");
        }
        bo.setProjectCategories(new ArrayList<>(cats));
        Set<String> stages = normalizeStages(bo.getApplyStages());
        if (stages.isEmpty()) {
            throw new ServiceException("适用阶段不能为空");
        }
        bo.setApplyStages(new ArrayList<>(stages));
        if (StringUtils.isNotBlank(bo.getRuleCode())) {
            long cnt = ruleMapper.selectCount(Wrappers.<RpmApplyRule>lambdaQuery()
                .eq(RpmApplyRule::getRuleCode, bo.getRuleCode())
                .ne(excludeRuleId != null, RpmApplyRule::getRuleId, excludeRuleId));
            if (cnt > 0) {
                throw new ServiceException("规则编码已存在：" + bo.getRuleCode());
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
                throw new ServiceException("项目类别仅支持 A、B、C、O(其他)");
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
                throw new ServiceException("适用阶段仅支持 1（预申报）或 2（正式申报）");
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
