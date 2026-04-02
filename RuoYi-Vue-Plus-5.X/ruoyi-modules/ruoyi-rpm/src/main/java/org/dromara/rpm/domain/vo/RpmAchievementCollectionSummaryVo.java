package org.dromara.rpm.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 成果归集汇总（统计口径 + 最近发布信息）
 */
@Data
public class RpmAchievementCollectionSummaryVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long projectId;

    /** 与成果登记 stats 接口一致 */
    private RpmAchievementStatsVo stats;

    /** 该项目下有发布日期的成果中，最晚一条的发布日；无则 null */
    private Date lastPublishDate;
}
