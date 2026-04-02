package org.dromara.rpm.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 审批管理查询参数
 */
@Data
public class RpmApprovalManageBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private String projectName;

    /**
     * 1预申报 2正式申报
     */
    private String applyStatusEq;

    /**
     * PENDING/APPROVED/REJECTED
     */
    private String approveStatusEq;
}
