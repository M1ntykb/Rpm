package org.dromara.rpm.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.core.validate.QueryGroup;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import org.dromara.rpm.domain.RpmProjectFile;

/**
 * 项目材料附件 BO
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = RpmProjectFile.class, reverseConvertGenerate = false)
public class RpmProjectFileBo extends BaseEntity {

    @NotNull(message = "附件主键不能为空", groups = {EditGroup.class})
    private Long fileId;

    @NotNull(message = "项目ID不能为空", groups = {QueryGroup.class, AddGroup.class, EditGroup.class})
    private Long projectId;

    @NotNull(message = "材料类型不能为空", groups = {AddGroup.class, EditGroup.class})
    private Long docTypeId;

    @NotNull(message = "文件不能为空", groups = {AddGroup.class, EditGroup.class})
    private Long ossId;

    private String fileName;

    private String remark;
}
