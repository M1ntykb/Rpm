package org.dromara.rpm.domain.bo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.core.validate.QueryGroup;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.util.Date;

/**
 * 项目留痕查询条件
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class RpmProjectTraceQueryBo extends BaseEntity {

    @NotNull(message = "项目ID不能为空", groups = {QueryGroup.class})
    private Long projectId;

    private String changeType;

    private String traceType;

    private Long operatorUserId;

    private Date operateTimeBegin;

    private Date operateTimeEnd;
}
