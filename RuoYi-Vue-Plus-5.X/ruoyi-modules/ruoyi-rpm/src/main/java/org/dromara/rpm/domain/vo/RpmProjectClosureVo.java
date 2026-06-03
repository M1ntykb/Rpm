package org.dromara.rpm.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.rpm.domain.RpmProjectClosure;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 项目结题归档视图对象
 */
@Data
@AutoMapper(target = RpmProjectClosure.class)
public class RpmProjectClosureVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long closureId;

    private Long projectId;

    private String closureSummary;

    private String acceptanceResult;

    private Date acceptanceDate;

    private Date archiveTime;

    private Long archiveUserId;

    @Translation(type = TransConstant.USER_ID_TO_NICKNAME, mapper = "archiveUserId")
    private String archiveUserName;

    private String archiveBoxNo;

    private String archiveLocation;

    private Long reportOssId;

    private String digitalArchivePath;

    private String remark;
}
