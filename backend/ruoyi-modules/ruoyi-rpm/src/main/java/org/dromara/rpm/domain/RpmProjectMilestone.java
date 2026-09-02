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
 * 项目里程碑
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("rpm_project_milestone")
public class RpmProjectMilestone extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "milestone_id")
    private Long milestoneId;

    private Long projectId;

    private String milestoneName;

    private String milestoneDesc;

    /** 字典 rpm_milestone_type：进度报告 / 中期验收 / 结题等 */
    private String milestoneType;

    /** 报告周期或期次说明，如 2024-03、2024年第12周 */
    private String reportPeriod;

    private Date planDate;

    private Date actualDate;

    /** 0未开始 1进行中 2已完成 3延期 */
    private String milestoneStatus;

    /** 前置里程碑ID（同项目；前置未完成时本里程碑禁止标记完成） */
    private Long predecessorId;

    /** 提醒提前量天数（逗号分隔，如 14,7,1；空 = 调度器默认 7/3/1） */
    private String remindDaysBefore;

    private String completionNote;

    /** 文档、报告等外链 */
    private String documentUrl;

    /** 附件 OSS ID，逗号分隔 */
    private String attachmentOssIds;

    private Integer sortOrder;

    private String remark;

    @TableLogic
    private String delFlag;
}
