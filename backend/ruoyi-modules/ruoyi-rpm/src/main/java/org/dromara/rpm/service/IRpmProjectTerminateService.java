package org.dromara.rpm.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.bo.RpmProjectTerminateApproveBo;
import org.dromara.rpm.domain.bo.RpmProjectTerminateBo;
import org.dromara.rpm.domain.vo.RpmProjectTerminateVo;

/**
 * 项目终止申请
 */
public interface IRpmProjectTerminateService {

    TableDataInfo<RpmProjectTerminateVo> queryPageList(RpmProjectTerminateBo bo, PageQuery pageQuery);

    RpmProjectTerminateVo queryById(Long terminateId);

    Boolean submitByBo(RpmProjectTerminateBo bo);

    Boolean approveByBo(RpmProjectTerminateApproveBo bo);

    Boolean finishByWorkflow(Long terminateId, Boolean approved, String message, Long operatorId);
}
