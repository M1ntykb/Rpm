package org.dromara.rpm.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.bo.RpmApplyRuleBo;
import org.dromara.rpm.domain.vo.RpmApplyRuleVo;

import java.util.Collection;

/**
 * 申报规则
 */
public interface IRpmApplyRuleService {

    TableDataInfo<RpmApplyRuleVo> queryPageList(RpmApplyRuleBo bo, PageQuery pageQuery);

    RpmApplyRuleVo queryById(Long ruleId);

    Boolean insertByBo(RpmApplyRuleBo bo);

    Boolean updateByBo(RpmApplyRuleBo bo);

    Boolean deleteWithValidByIds(Collection<Long> ids, boolean isValid);
}
