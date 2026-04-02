package org.dromara.rpm.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.bo.RpmBudgetExecutionBo;
import org.dromara.rpm.domain.vo.RpmBudgetExecutionVo;

import java.util.Collection;

/**
 * 预算执行服务
 */
public interface IRpmBudgetExecutionService {

    TableDataInfo<RpmBudgetExecutionVo> queryPageList(RpmBudgetExecutionBo bo, PageQuery pageQuery);

    RpmBudgetExecutionVo queryById(Long executionId);

    Boolean insertByBo(RpmBudgetExecutionBo bo);

    Boolean updateByBo(RpmBudgetExecutionBo bo);

    Boolean deleteWithValidByIds(Collection<Long> ids, boolean isValid);
}
