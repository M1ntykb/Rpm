package org.dromara.rpm.domain.bo;

import lombok.Data;

/**
 * 科研管理员将已终止项目恢复为在研
 */
@Data
public class RpmProjectTerminateRestoreBo {

    /** 恢复说明（可选，写入变更履历） */
    private String restoreRemark;
}
