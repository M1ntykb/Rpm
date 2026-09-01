package org.dromara.rpm.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 开放性课题扩展
 */
@Data
public class RpmProjectOpenExtBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Integer openYear;

    private String guideName;

    private String hostUnit;

    private String applicantOrg;

    private String eligibilityNote;

    private String guideOssIds;
}
