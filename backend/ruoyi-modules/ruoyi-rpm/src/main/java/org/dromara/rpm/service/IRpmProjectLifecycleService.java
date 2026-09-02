package org.dromara.rpm.service;

import org.dromara.rpm.domain.vo.RpmProjectLifecycleNodeVo;

import java.util.List;

/**
 * 项目生命周期时间轴（业务优化 5.3）：申报 → 立项 → 在研 → 结题验收 → 完结 → 归档。
 */
public interface IRpmProjectLifecycleService {

    /**
     * 项目生命周期节点列表（含当前卡点标记）。含项目归属校验（IDOR 防线）。
     */
    List<RpmProjectLifecycleNodeVo> listLifecycleNodes(Long projectId);
}
