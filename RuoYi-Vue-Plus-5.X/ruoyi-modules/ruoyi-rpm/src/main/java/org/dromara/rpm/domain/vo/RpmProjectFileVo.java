package org.dromara.rpm.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.rpm.domain.RpmProjectFile;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 项目材料附件视图
 */
@Data
@AutoMapper(target = RpmProjectFile.class)
public class RpmProjectFileVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long fileId;

    private Long projectId;

    private String projectNo;

    private String projectName;

    private Long docTypeId;

    /** 类型名称（服务层填充） */
    private String docTypeName;

    private Long ossId;

    @Translation(type = TransConstant.OSS_ID_TO_URL, mapper = "ossId")
    private String ossUrl;

    private String fileName;

    private String remark;

    private Date createTime;

    private Date updateTime;
}
