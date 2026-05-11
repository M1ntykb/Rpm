package org.dromara.rpm.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.rpm.domain.RpmProjectMilestone;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 项目里程碑视图
 */
@Data
@AutoMapper(target = RpmProjectMilestone.class)
public class RpmProjectMilestoneVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long milestoneId;

    private Long projectId;

    /** 列表总览展示：项目编号（服务层填充） */
    private String projectNo;

    /** 列表总览展示：项目名称（服务层填充） */
    private String projectName;

    private String milestoneName;

    private String milestoneDesc;

    private String milestoneType;

    private String reportPeriod;

    private Date planDate;

    private Date actualDate;

    /** 0未开始 1进行中 2已完成 3延期 */
    private String milestoneStatus;

    private String completionNote;

    private String documentUrl;

    private String attachmentOssIds;

    private Integer sortOrder;

    private String remark;

    private Date createTime;

    private Date updateTime;
}
