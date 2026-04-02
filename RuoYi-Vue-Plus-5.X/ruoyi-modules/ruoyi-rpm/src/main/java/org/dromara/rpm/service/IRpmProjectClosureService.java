package org.dromara.rpm.service;

import org.dromara.rpm.domain.vo.RpmProjectClosureVo;

/**
 * 项目结题归档服务
 */
public interface IRpmProjectClosureService {

    RpmProjectClosureVo queryByProjectId(Long projectId);
}
