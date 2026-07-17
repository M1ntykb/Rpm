package org.dromara.rpm.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 申报校验日志 rpm_apply_validate_log
 */
@Data
@TableName("rpm_apply_validate_log")
public class RpmApplyValidateLog implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "validate_log_id")
    private Long validateLogId;

    private String tenantId;

    private Long projectId;

    /** 1预申报 2正式申报 */
    private String applyStage;

    private Date validateTime;

    /** 0通过 1失败 */
    private String validateResult;

    private Integer failCount;

    private String validateDetail;

    private Long operatorId;

    private String remark;
}
