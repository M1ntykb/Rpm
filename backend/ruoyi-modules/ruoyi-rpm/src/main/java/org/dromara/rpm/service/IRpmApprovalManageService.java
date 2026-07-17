package org.dromara.rpm.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.bo.RpmApprovalManageBo;
import org.dromara.rpm.domain.bo.RpmApprovalSubmitBo;
import org.dromara.rpm.domain.vo.RpmApprovalManageVo;
import org.dromara.rpm.domain.vo.RpmProjectApprovalVo;

import java.util.List;

/**
 * 审批管理服务
 */
public interface IRpmApprovalManageService {

    TableDataInfo<RpmApprovalManageVo> queryPageList(RpmApprovalManageBo bo, PageQuery pageQuery);

    RpmApprovalManageVo queryDetail(Long projectId);

    List<RpmProjectApprovalVo> listApprovalHistory(Long projectId);

    Boolean approve(RpmApprovalSubmitBo bo);
}
