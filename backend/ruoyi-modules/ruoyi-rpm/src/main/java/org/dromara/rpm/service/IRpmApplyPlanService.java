package org.dromara.rpm.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.bo.RpmApplyPlanBo;
import org.dromara.rpm.domain.vo.RpmApplyPlanVo;

import java.util.Collection;
import java.util.List;

/**
 * 申报计划
 */
public interface IRpmApplyPlanService {

    /**
     * 已发布计划（用于项目申报下拉）
     */
    List<RpmApplyPlanVo> listPublishedOptions();

    /**
     * 已发布计划，可按用途过滤。
     */
    List<RpmApplyPlanVo> listPublishedOptions(String planPurpose);

    TableDataInfo<RpmApplyPlanVo> queryPageList(RpmApplyPlanBo bo, PageQuery pageQuery);

    RpmApplyPlanVo queryById(Long planId);

    Boolean insertByBo(RpmApplyPlanBo bo);

    Boolean updateByBo(RpmApplyPlanBo bo);

    Boolean deleteWithValidByIds(Collection<Long> ids, boolean isValid);

    /**
     * 状态流转：草稿/停用 -> 发布
     */
    Boolean publishPlan(Long planId);

    /**
     * 状态流转：发布 -> 截止
     */
    Boolean closePlan(Long planId);

    /**
     * 状态流转：草稿/发布 -> 停用
     */
    Boolean disablePlan(Long planId);

    /**
     * 状态流转：停用 -> 草稿
     */
    Boolean reopenDraft(Long planId);
}
