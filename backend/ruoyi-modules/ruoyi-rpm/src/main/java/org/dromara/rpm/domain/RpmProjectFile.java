package org.dromara.rpm.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.io.Serial;

/**
 * 项目材料附件（OSS 元数据）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("rpm_project_file")
public class RpmProjectFile extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "file_id")
    private Long fileId;

    private Long projectId;

    private Long docTypeId;

    private Long ossId;

    private String fileName;

    private String remark;

    @TableLogic
    private String delFlag;
}
