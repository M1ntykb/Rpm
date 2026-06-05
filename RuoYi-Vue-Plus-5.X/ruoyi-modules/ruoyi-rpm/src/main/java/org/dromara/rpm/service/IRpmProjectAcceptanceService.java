package org.dromara.rpm.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.bo.RpmProjectAcceptanceApproveBo;
import org.dromara.rpm.domain.bo.RpmProjectAcceptanceBo;
import org.dromara.rpm.domain.vo.RpmProjectAcceptanceVo;

/**
 * 项目验收评审申请
 */
public interface IRpmProjectAcceptanceService {

    TableDataInfo<RpmProjectAcceptanceVo> queryPageList(RpmProjectAcceptanceBo bo, PageQuery pageQuery);

    RpmProjectAcceptanceVo queryById(Long acceptanceId);

    Boolean submitByBo(RpmProjectAcceptanceBo bo);

    Boolean approveByBo(RpmProjectAcceptanceApproveBo bo);
}
