package org.dromara.rpm.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.rpm.domain.RpmAchievement;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 项目成果视图
 */
@Data
@AutoMapper(target = RpmAchievement.class)
public class RpmAchievementVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long achievementId;

    private Long projectId;

    private String projectNo;

    private String projectName;

    private String achvType;

    private String achvTitle;

    private String achvNo;

    private String achvLevel;

    private String publishOrg;

    private Date publishDate;

    private String authors;

    private Long mainOssId;

    private String extraOssIds;

    private String remark;

    private String isPublished;

    private Date publishTime;

    private Date createTime;

    private Date updateTime;
}
