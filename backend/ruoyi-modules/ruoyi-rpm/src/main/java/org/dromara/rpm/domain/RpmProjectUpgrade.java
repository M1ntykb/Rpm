package org.dromara.rpm.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.io.Serial;
import java.util.Date;

/**
 * 科研项目升级申报 rpm_project_upgrade
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("rpm_project_upgrade")
public class RpmProjectUpgrade extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "upgrade_id")
    private Long upgradeId;

    private Long projectId;

    private Long undertakingDeptId;

    private Long leaderUserId;

    private Long planId;

    private String fromCategory;

    private String toCategory;

    private String upgradeReason;

    private String beforeSnapshot;

    private String afterSnapshot;

    private String upgradeStatus;

    private Long flowInstanceId;

    private Long applyUserId;

    private Date applyTime;

    private Date finishTime;

    private String oldProjectNo;

    private String remark;

    @TableLogic
    private String delFlag;
}
