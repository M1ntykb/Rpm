package org.dromara.rpm.domain.bo;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 历史项目归档列表查询
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class RpmHistoricalArchiveQueryBo extends RpmProjectQueryBo {

    /** draft=补录草稿 archived=已归档历史项目 */
    private String archiveTab;
}
