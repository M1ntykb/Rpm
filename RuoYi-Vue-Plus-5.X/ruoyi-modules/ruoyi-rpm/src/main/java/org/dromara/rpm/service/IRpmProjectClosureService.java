package org.dromara.rpm.service;

import org.dromara.rpm.domain.bo.RpmHistoricalArchiveSaveBo;
import org.dromara.rpm.domain.vo.RpmProjectClosureVo;

/**
 * 项目结题归档服务
 */
public interface IRpmProjectClosureService {

    RpmProjectClosureVo queryByProjectId(Long projectId);

    /**
     * 按项目 upsert 结题归档信息（历史归档/资料补全）
     */
    void upsertByProjectId(Long projectId, RpmHistoricalArchiveSaveBo bo);
}
