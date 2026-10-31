package org.dromara.rpm.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import org.dromara.rpm.domain.RpmProjectPeriodRecord;

import java.util.Date;
import java.util.List;

/**
 * 项目月度/阶段填报 BO
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = RpmProjectPeriodRecord.class, reverseConvertGenerate = false)
public class RpmProjectPeriodRecordBo extends BaseEntity {

    @NotNull(message = "主键不能为空", groups = {EditGroup.class})
    private Long recordId;

    @NotNull(message = "项目ID不能为空", groups = {AddGroup.class, EditGroup.class})
    private Long projectId;

    @NotBlank(message = "填报类型不能为空", groups = {AddGroup.class, EditGroup.class})
    private String recordMode;

    private String bizYearMonth;

    private String phaseName;

    private String reportFrom;

    private String reportTo;

    private String sourceSnapshot;

    private List<RpmProjectPeriodPersonnelLineBo> personnelLines;

    private List<RpmProjectPeriodEquipmentLineBo> equipmentLines;

    private Date reportDate;

    private String progressSummary;

    private String equipmentUsage;

    private String personnelNote;

    private String remark;
}
