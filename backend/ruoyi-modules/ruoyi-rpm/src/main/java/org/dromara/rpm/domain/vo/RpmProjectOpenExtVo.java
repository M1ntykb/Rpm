package org.dromara.rpm.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

@Data
public class RpmProjectOpenExtVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long projectId;

    private Integer openYear;

    private String guideName;

    private String hostUnit;

    private String applicantOrg;

    private String eligibilityNote;

    private String guideOssIds;
}
