package org.dromara.rpm.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.bo.RpmProjectMilestoneBo;
import org.dromara.rpm.domain.vo.RpmProjectMilestoneSummaryVo;
import org.dromara.rpm.domain.vo.RpmProjectMilestoneVo;

import java.util.Collection;

/**
 * 项目里程碑服务
 */
public interface IRpmProjectMilestoneService {

    TableDataInfo<RpmProjectMilestoneVo> queryPageList(RpmProjectMilestoneBo bo, PageQuery pageQuery);

    RpmProjectMilestoneVo queryById(Long milestoneId);

    /**
     * 按项目汇总里程碑进度（节点类型分布、逾期、结题类节点是否完成等）
     */
    RpmProjectMilestoneSummaryVo querySummaryByProjectId(Long projectId);

    Boolean insertByBo(RpmProjectMilestoneBo bo);

    Boolean updateByBo(RpmProjectMilestoneBo bo);

    Boolean deleteWithValidByIds(Collection<Long> ids, boolean isValid);
}
