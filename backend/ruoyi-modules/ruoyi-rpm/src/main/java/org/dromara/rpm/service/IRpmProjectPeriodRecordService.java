package org.dromara.rpm.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.bo.RpmProjectPeriodEquipmentLineBo;
import org.dromara.rpm.domain.bo.RpmProjectPeriodPersonnelLineBo;
import org.dromara.rpm.domain.bo.RpmProjectPeriodRecordBo;
import org.dromara.rpm.domain.bo.RpmProjectReportPreviewBo;
import org.dromara.rpm.domain.vo.RpmProjectPeriodEquipmentVo;
import org.dromara.rpm.domain.vo.RpmProjectPeriodPersonnelVo;
import org.dromara.rpm.domain.vo.RpmProjectPeriodRecordVo;

import java.util.Collection;
import java.util.List;

/**
 * 项目月度/阶段填报
 */
public interface IRpmProjectPeriodRecordService {

    TableDataInfo<RpmProjectPeriodRecordVo> queryPageList(RpmProjectPeriodRecordBo bo, PageQuery pageQuery);

    RpmProjectPeriodRecordVo queryById(Long recordId);

    Boolean insertByBo(RpmProjectPeriodRecordBo bo);

    Boolean updateByBo(RpmProjectPeriodRecordBo bo);

    Boolean deleteWithValidByIds(Collection<Long> ids, boolean isValid);

    List<RpmProjectPeriodPersonnelVo> listPersonnelLines(Long recordId);

    Boolean savePersonnelLines(Long recordId, List<RpmProjectPeriodPersonnelLineBo> lines);

    List<RpmProjectPeriodEquipmentVo> listEquipmentLines(Long recordId);

    Boolean saveEquipmentLines(Long recordId, List<RpmProjectPeriodEquipmentLineBo> lines);

    /**
     * 汇总指定自然月的月度填报与预算执行，自动生成阶段（PHASE）报告
     */
    Long generateStageReport(Long projectId, String phaseName, String bizYearMonth);

    RpmProjectPeriodRecordVo previewReport(RpmProjectReportPreviewBo bo);

    RpmProjectPeriodRecordVo reusePrevious(Long projectId, String bizYearMonth);

    Long saveDraft(RpmProjectPeriodRecordBo bo);
}
