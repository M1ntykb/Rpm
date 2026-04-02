package org.dromara.rpm.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 项目字段变更申请 VO
 */
@Data
public class RpmProjectChangeVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long changeId;

    private Long projectId;

    private String projectName;

    private String projectNo;

    private String changeTitle;

    private String changeContent;

    private String beforeSnapshot;

    private String afterSnapshot;

    private String changeStatus;

    private Long flowInstanceId;

    private Long applyUserId;

    private String applyUserName;

    private Date applyTime;

    private Date finishTime;

    private String remark;
}

