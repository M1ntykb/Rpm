package org.dromara.rpm.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 工时报表查询条件
 */
@Data
public class RpmProjectTimesheetQueryBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 可选；不传则按数据权限聚合可读在研项目 */
    private Long projectId;

    /** 归属年月起（YYYY-MM，含） */
    private String bizYearMonthBegin;

    /** 归属年月止（YYYY-MM，含） */
    private String bizYearMonthEnd;

    /** 人员姓名模糊 */
    private String personName;
}
