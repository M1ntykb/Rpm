package org.dromara.rpm.domain.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 历史项目归档详情（项目 + 结题信息）
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class RpmHistoricalArchiveDetailVo extends RpmProjectVo {

    private RpmProjectClosureVo closure;
}
