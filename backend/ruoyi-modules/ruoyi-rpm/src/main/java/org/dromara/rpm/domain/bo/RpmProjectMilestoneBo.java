package org.dromara.rpm.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.core.validate.QueryGroup;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import org.dromara.rpm.domain.RpmProjectMilestone;

import java.util.Date;

/**
 * 项目里程碑业务对象
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = RpmProjectMilestone.class, reverseConvertGenerate = false)
public class RpmProjectMilestoneBo extends BaseEntity {

    @NotNull(message = "里程碑主键不能为空", groups = {EditGroup.class})
    private Long milestoneId;

    @NotNull(message = "项目ID不能为空", groups = {AddGroup.class, EditGroup.class})
    private Long projectId;

    @NotBlank(message = "里程碑名称不能为空", groups = {AddGroup.class, EditGroup.class})
    private String milestoneName;

    private String milestoneDesc;

    /** 查询/表单：字典 rpm_milestone_type */
    private String milestoneType;

    /** 报告周期/期次，支持列表模糊查询 */
    private String reportPeriod;

    private Date planDate;

    private Date actualDate;

    /** 0未开始 1进行中 2已完成 3延期 */
    private String milestoneStatus;

    /** 前置里程碑ID（同项目；前置未完成时禁止标记完成） */
    private Long predecessorId;

    /** 提醒提前量天数（逗号分隔，如 14,7,1；空=默认 7/3/1） */
    @Pattern(regexp = "^$|^\\d{1,3}(,\\d{1,3}){0,4}$", message = "提醒提前量格式应为逗号分隔天数，如 14,7,1", groups = {AddGroup.class, EditGroup.class})
    private String remindDaysBefore;

    private String completionNote;

    /** 材料外链：仅允许 http/https，防 javascript: 协议存储型 XSS */
    @Pattern(regexp = "^$|^https?://\\S{1,492}$", message = "材料链接仅支持 http/https 格式", groups = {AddGroup.class, EditGroup.class})
    private String documentUrl;

    private String attachmentOssIds;

    private Integer sortOrder;

    private String remark;

    /** 变更原因（仅更新时写入履历，不落里程碑表） */
    private String changeReason;
}
