package org.dromara.rpm.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.rpm.domain.RpmProjectPeriodRecord;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 项目月度/阶段填报 VO
 */
@Data
@AutoMapper(target = RpmProjectPeriodRecord.class)
public class RpmProjectPeriodRecordVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long recordId;

    private Long projectId;

    private String projectNo;

    private String projectName;

    private String recordMode;

    @Translation(type = TransConstant.DICT_TYPE_TO_LABEL, mapper = "recordMode", other = "rpm_period_record_mode")
    private String recordModeLabel;

    private String bizYearMonth;

    private String phaseName;

    private String reportFrom;

    private String reportTo;

    private String sourceSnapshot;

    private Date reportDate;

    private String progressSummary;

    private String equipmentUsage;

    private String personnelNote;

    private String remark;

    /** 人员工时明细（详情接口填充） */
    private List<RpmProjectPeriodPersonnelVo> personnelLines;

    /** 设备使用明细（详情接口填充） */
    private List<RpmProjectPeriodEquipmentVo> equipmentLines;

    private Date createTime;

    private Date updateTime;
}
