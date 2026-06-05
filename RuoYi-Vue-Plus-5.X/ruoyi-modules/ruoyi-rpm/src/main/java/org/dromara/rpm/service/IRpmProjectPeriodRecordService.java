package org.dromara.rpm.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.bo.RpmProjectPeriodEquipmentLineBo;
import org.dromara.rpm.domain.bo.RpmProjectPeriodPersonnelLineBo;
import org.dromara.rpm.domain.bo.RpmProjectPeriodRecordBo;
import org.dromara.rpm.domain.bo.RpmProjectTimesheetQueryBo;
import org.dromara.rpm.domain.vo.RpmProjectPeriodEquipmentVo;
import org.dromara.rpm.domain.vo.RpmProjectPeriodPersonnelVo;
import org.dromara.rpm.domain.vo.RpmProjectPeriodRecordVo;
import org.dromara.rpm.domain.vo.RpmProjectTimesheetReportVo;
import org.dromara.rpm.domain.vo.RpmProjectTimesheetRowVo;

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

    RpmProjectTimesheetReportVo queryTimesheetReport(RpmProjectTimesheetQueryBo bo, PageQuery pageQuery);

    List<RpmProjectTimesheetRowVo> listTimesheetExportRows(RpmProjectTimesheetQueryBo bo);

    /**
     * 汇总指定自然月的月度填报与预算执行，自动生成阶段（PHASE）报告
     */
    Long generateStageReport(Long projectId, String phaseName, String bizYearMonth);
}
