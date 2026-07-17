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
 * 科研项目字段变更申请 rpm_project_change
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("rpm_project_change")
public class RpmProjectChange extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "change_id")
    private Long changeId;

    private Long projectId;

    /** 承担部门（与 rpm_project 冗余，数据权限与项目列表一致） */
    private Long undertakingDeptId;

    /** 项目负责人（与 rpm_project 冗余，数据权限与项目列表一致） */
    private Long leaderUserId;

    private String changeTitle;

    private String changeContent;

    /** FIELD_CHANGE / COLLECTION_SUBMIT */
    private String changeKind;

    /** 变更前快照 JSON */
    private String beforeSnapshot;

    /** 变更后快照 JSON */
    private String afterSnapshot;

    /** DRAFT / APPROVING / APPROVED / REJECTED */
    private String changeStatus;

    private Long flowInstanceId;

    private Long applyUserId;

    private Date applyTime;

    private Date finishTime;

    private String remark;

    /** 是否超期延期申请（0否 1是） */
    private String isOverdueExtension;

    /** 超期延期原因 */
    private String overdueReason;

    @TableLogic
    private String delFlag;
}

