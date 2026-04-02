package org.dromara.rpm.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.rpm.domain.RpmProjectStatusLog;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 项目结构化变更履历（与概要设计「变更类操作须留痕、可导出」对齐）
 */
@Data
@AutoMapper(target = RpmProjectStatusLog.class)
public class RpmProjectStatusLogVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long logId;

    private Long projectId;

    /** 如 PROJECT_STATUS、APPLY_STATUS */
    private String changeType;

    private String fieldCode;

    private String beforeValue;

    private String afterValue;

    private String changeReason;

    private Long operatorId;

    @Translation(type = TransConstant.USER_ID_TO_NICKNAME, mapper = "operatorId")
    private String operatorNickName;

    private Date operateTime;

    private String remark;
}
