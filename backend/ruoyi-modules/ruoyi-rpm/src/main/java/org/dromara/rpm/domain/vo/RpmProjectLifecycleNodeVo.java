package org.dromara.rpm.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 项目生命周期时间轴节点（业务优化 5.3）。
 */
@Data
public class RpmProjectLifecycleNodeVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 阶段标识：DRAFT / APPROVAL / IN_PROGRESS / ACCEPTANCE / COMPLETED / ARCHIVED */
    private String stageKey;

    /** 阶段名称（展示用） */
    private String stageName;

    /** 节点状态：REACHED 已达成 / CURRENT 当前卡点 / PENDING 未到达 */
    private String nodeStatus;

    /** 达成时间（未到达为 null） */
    private Date occurTime;

    /** 办理人 ID（可从履历推断时） */
    private Long operatorId;

    /** 补充说明（如中止/终止原因、归档确认） */
    private String note;
}
