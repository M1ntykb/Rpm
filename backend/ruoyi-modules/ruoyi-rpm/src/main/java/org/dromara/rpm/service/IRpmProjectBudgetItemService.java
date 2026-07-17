package org.dromara.rpm.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.bo.RpmProjectBudgetItemBatchSaveBo;
import org.dromara.rpm.domain.bo.RpmProjectBudgetItemBo;
import org.dromara.rpm.domain.vo.RpmProjectBudgetItemVo;

import java.util.Collection;

/**
 * 项目预算明细服务
 */
public interface IRpmProjectBudgetItemService {

    TableDataInfo<RpmProjectBudgetItemVo> queryPageList(RpmProjectBudgetItemBo bo, PageQuery pageQuery);

    RpmProjectBudgetItemVo queryById(Long itemId);

    Boolean insertByBo(RpmProjectBudgetItemBo bo);

    Boolean updateByBo(RpmProjectBudgetItemBo bo);

    Boolean deleteWithValidByIds(Collection<Long> ids, boolean isValid);

    /**
     * 按《科研项目费用预算表》整表保存（万元在前端换算为元提交）
     */
    Boolean saveApplyBudgetTable(RpmProjectBudgetItemBatchSaveBo bo);
}
