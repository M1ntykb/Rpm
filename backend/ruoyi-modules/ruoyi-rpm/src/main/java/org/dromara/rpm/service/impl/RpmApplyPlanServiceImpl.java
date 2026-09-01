package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.RpmApplyPlan;
import org.dromara.rpm.domain.RpmProjectApply;
import org.dromara.rpm.domain.bo.RpmApplyPlanBo;
import org.dromara.rpm.domain.vo.RpmApplyPlanVo;
import org.dromara.rpm.mapper.RpmApplyPlanMapper;
import org.dromara.rpm.mapper.RpmProjectApplyMapper;
import org.dromara.rpm.domain.constant.RpmPlanPurpose;
import org.dromara.rpm.service.IRpmApplyPlanService;
import org.dromara.rpm.service.support.RpmApplyConfigErrorMessages;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Date;
import java.util.List;

/**
 * 申报计划
 */
@RequiredArgsConstructor
@Service
@DS("slave")
public class RpmApplyPlanServiceImpl implements IRpmApplyPlanService {

    private static final String PLAN_DRAFT = "0";
    private static final String PLAN_PUBLISHED = "1";
    private static final String PLAN_CLOSED = "2";
    private static final String PLAN_DISABLED = "3";

    private final RpmApplyPlanMapper applyPlanMapper;
    private final RpmProjectApplyMapper projectApplyMapper;

    @Override
    public List<RpmApplyPlanVo> listPublishedOptions() {
        return listPublishedOptions(null);
    }

    @Override
    public List<RpmApplyPlanVo> listPublishedOptions(String planPurpose) {
        List<RpmApplyPlan> list = applyPlanMapper.selectList(
            Wrappers.<RpmApplyPlan>lambdaQuery()
                .eq(RpmApplyPlan::getPlanStatus, "1")
                .eq(StringUtils.isNotBlank(planPurpose), RpmApplyPlan::getPlanPurpose, planPurpose)
                .orderByDesc(RpmApplyPlan::getPlanYear)
                .orderByDesc(RpmApplyPlan::getPlanId));
        return list.stream().map(RpmApplyPlanServiceImpl::applyPlanToVo).toList();
    }

    @Override
    public TableDataInfo<RpmApplyPlanVo> queryPageList(RpmApplyPlanBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<RpmApplyPlan> lqw = buildQueryWrapper(bo);
        Page<RpmApplyPlanVo> page = applyPlanMapper.selectVoPage(pageQuery.build(), lqw);
        return TableDataInfo.build(page);
    }

    @Override
    public RpmApplyPlanVo queryById(Long planId) {
        return applyPlanMapper.selectVoById(planId);
    }

    @Override
    public Boolean insertByBo(RpmApplyPlanBo bo) {
        RpmApplyPlan add = applyPlanFromBo(bo);
        validEntityBeforeSave(add, null, true);
        if (StringUtils.isBlank(add.getPlanStatus())) {
            add.setPlanStatus("0");
        }
        if (StringUtils.isBlank(add.getCanPreApply())) {
            add.setCanPreApply("Y");
        }
        if (StringUtils.isBlank(add.getCanFormalApply())) {
            add.setCanFormalApply("Y");
        }
        touchPublishTimeOnRelease(null, add);
        return applyPlanMapper.insert(add) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateByBo(RpmApplyPlanBo bo) {
        RpmApplyPlan exist = applyPlanMapper.selectByIdForUpdate(bo.getPlanId());
        if (exist == null) {
            throw RpmApplyConfigErrorMessages.planNotFound();
        }
        RpmApplyPlan update = applyPlanFromBo(bo);
        if (update.getPublishTime() == null) {
            update.setPublishTime(exist.getPublishTime());
        }
        validEntityBeforeSave(update, exist.getPlanId(), false);
        touchPublishTimeOnRelease(exist, update);
        return applyPlanMapper.updateById(update) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteWithValidByIds(Collection<Long> ids, boolean isValid) {
        if (isValid) {
            for (Long planId : ids) {
                long cnt = projectApplyMapper.selectCount(
                    Wrappers.<RpmProjectApply>lambdaQuery().eq(RpmProjectApply::getPlanId, planId));
                if (cnt > 0) {
                    throw RpmApplyConfigErrorMessages.planDeleteReferenced(planId);
                }
            }
        }
        return applyPlanMapper.deleteByIds(ids) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean publishPlan(Long planId) {
        RpmApplyPlan plan = mustGetForUpdate(planId);
        if (!(PLAN_DRAFT.equals(plan.getPlanStatus()) || PLAN_DISABLED.equals(plan.getPlanStatus()))) {
            throw RpmApplyConfigErrorMessages.planPublishStatusInvalid();
        }
        if (plan.getApplyStartTime() == null || plan.getApplyEndTime() == null) {
            throw RpmApplyConfigErrorMessages.planPublishWindowRequired();
        }
        plan.setPlanStatus(PLAN_PUBLISHED);
        if (plan.getPublishTime() == null) {
            plan.setPublishTime(new Date());
        }
        return applyPlanMapper.updateById(plan) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean closePlan(Long planId) {
        RpmApplyPlan plan = mustGetForUpdate(planId);
        if (!PLAN_PUBLISHED.equals(plan.getPlanStatus())) {
            throw RpmApplyConfigErrorMessages.planCloseStatusInvalid();
        }
        plan.setPlanStatus(PLAN_CLOSED);
        return applyPlanMapper.updateById(plan) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean disablePlan(Long planId) {
        RpmApplyPlan plan = mustGetForUpdate(planId);
        if (!(PLAN_DRAFT.equals(plan.getPlanStatus()) || PLAN_PUBLISHED.equals(plan.getPlanStatus()))) {
            throw RpmApplyConfigErrorMessages.planDisableStatusInvalid();
        }
        plan.setPlanStatus(PLAN_DISABLED);
        return applyPlanMapper.updateById(plan) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean reopenDraft(Long planId) {
        RpmApplyPlan plan = mustGetForUpdate(planId);
        if (!PLAN_DISABLED.equals(plan.getPlanStatus())) {
            throw RpmApplyConfigErrorMessages.planReopenStatusInvalid();
        }
        plan.setPlanStatus(PLAN_DRAFT);
        return applyPlanMapper.updateById(plan) > 0;
    }

    private static RpmApplyPlan applyPlanFromBo(RpmApplyPlanBo bo) {
        RpmApplyPlan e = new RpmApplyPlan();
        e.setPlanId(bo.getPlanId());
        e.setPlanName(bo.getPlanName());
        e.setPlanYear(bo.getPlanYear());
        e.setPlanCode(bo.getPlanCode());
        e.setProjectCategory(bo.getProjectCategory());
        e.setPlanPurpose(bo.getPlanPurpose());
        e.setUndertakingDeptId(bo.getUndertakingDeptId());
        e.setPublishTime(bo.getPublishTime());
        e.setApplyStartTime(bo.getApplyStartTime());
        e.setApplyEndTime(bo.getApplyEndTime());
        e.setPlanStatus(bo.getPlanStatus());
        e.setCanPreApply(bo.getCanPreApply());
        e.setCanFormalApply(bo.getCanFormalApply());
        e.setAnnualBudgetLimit(bo.getAnnualBudgetLimit());
        e.setSingleBudgetLimit(bo.getSingleBudgetLimit());
        e.setGuideContent(bo.getGuideContent());
        e.setAttachmentOssIds(bo.getAttachmentOssIds());
        e.setRemark(bo.getRemark());
        e.setCreateDept(bo.getCreateDept());
        e.setCreateBy(bo.getCreateBy());
        e.setCreateTime(bo.getCreateTime());
        e.setUpdateBy(bo.getUpdateBy());
        e.setUpdateTime(bo.getUpdateTime());
        return e;
    }

    private static RpmApplyPlanVo applyPlanToVo(RpmApplyPlan plan) {
        RpmApplyPlanVo vo = new RpmApplyPlanVo();
        vo.setPlanId(plan.getPlanId());
        vo.setPlanName(plan.getPlanName());
        vo.setPlanYear(plan.getPlanYear());
        vo.setPlanCode(plan.getPlanCode());
        vo.setProjectCategory(plan.getProjectCategory());
        vo.setPlanPurpose(plan.getPlanPurpose());
        vo.setUndertakingDeptId(plan.getUndertakingDeptId());
        vo.setPublishTime(plan.getPublishTime());
        vo.setApplyStartTime(plan.getApplyStartTime());
        vo.setApplyEndTime(plan.getApplyEndTime());
        vo.setPlanStatus(plan.getPlanStatus());
        vo.setCanPreApply(plan.getCanPreApply());
        vo.setCanFormalApply(plan.getCanFormalApply());
        vo.setAnnualBudgetLimit(plan.getAnnualBudgetLimit());
        vo.setSingleBudgetLimit(plan.getSingleBudgetLimit());
        vo.setGuideContent(plan.getGuideContent());
        vo.setAttachmentOssIds(plan.getAttachmentOssIds());
        vo.setRemark(plan.getRemark());
        vo.setCreateTime(plan.getCreateTime());
        vo.setUpdateTime(plan.getUpdateTime());
        return vo;
    }

    private LambdaQueryWrapper<RpmApplyPlan> buildQueryWrapper(RpmApplyPlanBo bo) {
        LambdaQueryWrapper<RpmApplyPlan> lqw = Wrappers.lambdaQuery();
        lqw.like(StringUtils.isNotBlank(bo.getPlanName()), RpmApplyPlan::getPlanName, bo.getPlanName());
        lqw.eq(bo.getPlanYear() != null, RpmApplyPlan::getPlanYear, bo.getPlanYear());
        lqw.eq(StringUtils.isNotBlank(bo.getPlanStatusEq()), RpmApplyPlan::getPlanStatus, bo.getPlanStatusEq());
        lqw.eq(StringUtils.isNotBlank(bo.getProjectCategory()), RpmApplyPlan::getProjectCategory, bo.getProjectCategory());
        lqw.eq(StringUtils.isNotBlank(bo.getPlanPurposeEq()), RpmApplyPlan::getPlanPurpose, bo.getPlanPurposeEq());
        lqw.orderByDesc(RpmApplyPlan::getPlanYear).orderByDesc(RpmApplyPlan::getPlanId);
        return lqw;
    }

    private RpmApplyPlan mustGet(Long planId) {
        RpmApplyPlan plan = applyPlanMapper.selectById(planId);
        if (plan == null) {
            throw RpmApplyConfigErrorMessages.planNotFound();
        }
        return plan;
    }

    private RpmApplyPlan mustGetForUpdate(Long planId) {
        RpmApplyPlan plan = applyPlanMapper.selectByIdForUpdate(planId);
        if (plan == null) {
            throw RpmApplyConfigErrorMessages.planNotFound();
        }
        return plan;
    }

    private void validEntityBeforeSave(RpmApplyPlan entity, Long excludePlanId, boolean isInsert) {
        if (StringUtils.isNotBlank(entity.getProjectCategory())) {
            String c = entity.getProjectCategory().toUpperCase();
            if (!c.equals("A") && !c.equals("B") && !c.equals("C") && !c.equals("O")) {
                throw RpmApplyConfigErrorMessages.planCategoryInvalid();
            }
            entity.setProjectCategory(c);
        }
        if (StringUtils.isBlank(entity.getPlanPurpose())) {
            String c = entity.getProjectCategory();
            if ("A".equalsIgnoreCase(c) || "B".equalsIgnoreCase(c)) {
                entity.setPlanPurpose(RpmPlanPurpose.UPGRADE);
            } else if ("O".equalsIgnoreCase(c)) {
                entity.setPlanPurpose(RpmPlanPurpose.NEW_APPLY);
            } else {
                entity.setPlanPurpose(RpmPlanPurpose.NEW_APPLY);
            }
        } else {
            String purpose = RpmPlanPurpose.normalize(entity.getPlanPurpose());
            if (!RpmPlanPurpose.isKnown(purpose)) {
                throw RpmApplyConfigErrorMessages.planPurposeInvalid();
            }
            entity.setPlanPurpose(purpose);
        }
        if (entity.getApplyStartTime() != null && entity.getApplyEndTime() != null
            && entity.getApplyEndTime().before(entity.getApplyStartTime())) {
            throw RpmApplyConfigErrorMessages.planEndBeforeStart();
        }
        if (StringUtils.isNotBlank(entity.getPlanCode())) {
            long cnt = applyPlanMapper.selectCount(Wrappers.<RpmApplyPlan>lambdaQuery()
                .eq(RpmApplyPlan::getPlanCode, entity.getPlanCode())
                .ne(excludePlanId != null, RpmApplyPlan::getPlanId, excludePlanId));
            if (cnt > 0) {
                throw RpmApplyConfigErrorMessages.planCodeDuplicate(entity.getPlanCode());
            }
        }
    }

    /**
     * 首次发布为「已发布」时自动写入发布时间
     */
    private void touchPublishTimeOnRelease(RpmApplyPlan before, RpmApplyPlan after) {
        if (!"1".equals(after.getPlanStatus())) {
            return;
        }
        if (before != null && "1".equals(before.getPlanStatus())) {
            return;
        }
        if (after.getPublishTime() == null) {
            after.setPublishTime(new Date());
        }
    }
}
