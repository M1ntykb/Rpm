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
 * 项目成果表 rpm_achievement
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("rpm_achievement")
public class RpmAchievement extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "achievement_id")
    private Long achievementId;

    private Long projectId;

    /** PAPER/PATENT/SOFTWARE_COPYRIGHT/BOOK/AWARD/STANDARD/OTHER */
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

    /** 是否已发布至门户（0否 1是） */
    private String isPublished;

    private Date publishTime;

    @TableLogic
    private String delFlag;
}
