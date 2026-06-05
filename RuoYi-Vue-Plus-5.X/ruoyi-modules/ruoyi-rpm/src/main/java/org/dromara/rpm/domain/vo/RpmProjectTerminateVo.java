package org.dromara.rpm.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.rpm.domain.RpmProjectTerminate;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 项目终止申请 VO
 */
@Data
@AutoMapper(target = RpmProjectTerminate.class)
public class RpmProjectTerminateVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long terminateId;

    private Long projectId;

    private String projectName;

    private String projectNo;

    private String applyReason;

    private String terminateStatus;

    private String approveRemark;

    private Long submitUserId;

    private Long approveUserId;

    private Date submitTime;

    private Date finishTime;

    private Long flowInstanceId;

    private String remark;
}
