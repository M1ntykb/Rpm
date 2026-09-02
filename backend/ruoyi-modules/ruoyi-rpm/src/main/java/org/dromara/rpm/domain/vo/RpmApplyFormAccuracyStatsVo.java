package org.dromara.rpm.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 申报表识别准确率统计（未修订字段 / 已回填字段）。
 */
@Data
public class RpmApplyFormAccuracyStatsVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long projectId;

    /** 已回填并记下来源的字段数 */
    private int appliedFieldCount;

    /** 相对识别原文发生过人工修订的字段数 */
    private int revisedFieldCount;

    private int unrevisedFieldCount;

    /**
     * 未修订 / 已回填，0～1；无回填记录时为 null。
     */
    private BigDecimal accuracyRate;

    /** 最近一次识别结果中标记需复核的字段数 */
    private int reviewFieldCount;

    private Boolean viaOcr;
}
