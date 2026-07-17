package org.dromara.rpm.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * 项目里程碑汇总（进度看板）
 */
@Data
public class RpmProjectMilestoneSummaryVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long projectId;

    private Long totalCount;

    private Long notStartedCount;

    private Long inProgressCount;

    private Long completedCount;

    private Long deferredCount;

    /** 计划日早于今天且未完成（状态≠2） */
    private Long overdueCount;

    /** 是否已有「结题/验收报告」类且已完成节点 */
    private Boolean finalClosureCompleted;

    /** 里程碑类型 -> 数量 */
    private Map<String, Long> countByMilestoneType = new HashMap<>();
}
