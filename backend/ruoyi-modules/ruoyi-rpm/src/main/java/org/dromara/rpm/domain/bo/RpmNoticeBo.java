package org.dromara.rpm.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import org.dromara.rpm.domain.RpmNotice;

import java.util.Date;
import java.util.List;

/**
 * RPM 公告业务对象
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = RpmNotice.class, reverseConvertGenerate = false)
public class RpmNoticeBo extends BaseEntity {

    @NotNull(message = "公告主键不能为空", groups = {EditGroup.class})
    private Long noticeId;

    @NotBlank(message = "标题不能为空", groups = {AddGroup.class, EditGroup.class})
    private String title;

    private String content;

    private String noticeType;

    private String status;

    private Date publishTime;

    private Long publisherUserId;

    private String remark;

    /** 目标部门（勾选节点，发布时展开下级） */
    @NotEmpty(message = "请选择目标组织部门", groups = {AddGroup.class, EditGroup.class})
    private List<Long> deptIds;
}
