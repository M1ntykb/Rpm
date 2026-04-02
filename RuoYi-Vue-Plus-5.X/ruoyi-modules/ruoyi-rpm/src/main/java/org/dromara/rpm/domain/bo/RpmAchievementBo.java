package org.dromara.rpm.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.core.validate.QueryGroup;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import org.dromara.rpm.domain.RpmAchievement;

import java.util.Date;

/**
 * 项目成果业务对象
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = RpmAchievement.class, reverseConvertGenerate = false)
public class RpmAchievementBo extends BaseEntity {

    @NotNull(message = "成果主键不能为空", groups = {EditGroup.class})
    private Long achievementId;

    @NotNull(message = "项目ID不能为空", groups = {QueryGroup.class, AddGroup.class, EditGroup.class})
    private Long projectId;

    @NotBlank(message = "成果类型不能为空", groups = {AddGroup.class, EditGroup.class})
    private String achvType;

    @NotBlank(message = "成果名称不能为空", groups = {AddGroup.class, EditGroup.class})
    private String achvTitle;

    private String achvNo;

    private String achvLevel;

    private String publishOrg;

    private Date publishDate;

    private String authors;

    private Long mainOssId;

    private String extraOssIds;

    private String remark;
}
