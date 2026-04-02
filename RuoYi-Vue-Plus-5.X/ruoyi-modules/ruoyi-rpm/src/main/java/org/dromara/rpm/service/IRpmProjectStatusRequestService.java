package org.dromara.rpm.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.bo.RpmProjectStatusRequestApproveBo;
import org.dromara.rpm.domain.bo.RpmProjectStatusRequestBo;
import org.dromara.rpm.domain.vo.RpmProjectStatusRequestVo;

/**
 * 项目状态变更申请
 */
public interface IRpmProjectStatusRequestService {

    TableDataInfo<RpmProjectStatusRequestVo> queryPageList(RpmProjectStatusRequestBo bo, PageQuery pageQuery);

    RpmProjectStatusRequestVo queryById(Long requestId);

    Boolean submitByBo(RpmProjectStatusRequestBo bo);

    Boolean approveByBo(RpmProjectStatusRequestApproveBo bo);
}
