package org.dromara.rpm.domain.bo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

/**
 * 历史项目归档保存（主表可写字段 + 结题信息）
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class RpmHistoricalArchiveSaveBo extends RpmProjectSaveBo {

    /** 历史补录允许填写项目编号（常规申报编号由服务端生成，不在 {@link RpmProjectSaveBo} 白名单） */
    private String projectNo;

    private String closureSummary;

    private String acceptanceResult;

    private Date acceptanceDate;

    private String archiveBoxNo;

    private String archiveLocation;

    private Long reportOssId;

    private String digitalArchivePath;

    private String closureRemark;
}
