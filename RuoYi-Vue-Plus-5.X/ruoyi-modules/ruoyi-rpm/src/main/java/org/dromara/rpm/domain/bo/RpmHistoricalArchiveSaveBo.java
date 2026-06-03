package org.dromara.rpm.domain.bo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

/**
 * 历史项目归档保存（主表 + 结题信息）
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class RpmHistoricalArchiveSaveBo extends RpmProjectBo {

    private String closureSummary;

    private String acceptanceResult;

    private Date acceptanceDate;

    private String archiveBoxNo;

    private String archiveLocation;

    private Long reportOssId;

    private String digitalArchivePath;

    private String closureRemark;
}
