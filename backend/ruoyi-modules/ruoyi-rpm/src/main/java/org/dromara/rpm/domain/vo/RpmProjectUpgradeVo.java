package org.dromara.rpm.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.rpm.domain.RpmProjectUpgrade;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 升级申报视图
 */
@Data
@AutoMapper(target = RpmProjectUpgrade.class)
public class RpmProjectUpgradeVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long upgradeId;

    private Long projectId;

    private String projectNo;

    private String projectName;

    private Long planId;

    private String fromCategory;

    private String toCategory;

    private String upgradeReason;

    private String beforeSnapshot;

    private String afterSnapshot;

    private String upgradeStatus;

    private Long flowInstanceId;

    private Long applyUserId;

    @Translation(type = TransConstant.USER_ID_TO_NICKNAME, mapper = "applyUserId")
    private String applyUserName;

    private Date applyTime;

    private Date finishTime;

    private String oldProjectNo;

    private String remark;

    private Date createTime;
}
