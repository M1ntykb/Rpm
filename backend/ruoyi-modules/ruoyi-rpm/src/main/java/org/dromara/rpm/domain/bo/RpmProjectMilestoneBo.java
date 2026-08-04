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

    private String completionNote;

    /** 材料外链：仅允许 http/https，防 javascript: 协议存储型 XSS */
    @Pattern(regexp = "^$|^https?://\\S{1,492}$", message = "材料链接仅支持 http/https 格式", groups = {AddGroup.class, EditGroup.class})
    private String documentUrl;

    private String attachmentOssIds;

    private Integer sortOrder;

    private String remark;
}
