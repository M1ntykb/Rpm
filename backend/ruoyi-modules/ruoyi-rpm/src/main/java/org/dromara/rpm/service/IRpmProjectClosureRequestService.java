package org.dromara.rpm.service;

import org.dromara.rpm.domain.vo.RpmProjectClosureRequestVo;

/**
 * 项目结题完结申请
 */
public interface IRpmProjectClosureRequestService {

    RpmProjectClosureRequestVo queryById(Long requestId);

    /**
     * 工作流办结回写
     */
    Boolean finishByWorkflow(Long requestId, Boolean approved, String message, Long operatorId);
}
