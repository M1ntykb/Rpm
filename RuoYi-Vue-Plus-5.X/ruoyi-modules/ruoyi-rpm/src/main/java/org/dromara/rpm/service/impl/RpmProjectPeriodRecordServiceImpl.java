package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.RpmBudgetExecution;
import org.dromara.rpm.domain.RpmProjectPeriodEquipment;
import org.dromara.rpm.domain.RpmProjectPeriodPersonnel;
import org.dromara.rpm.domain.RpmProjectPeriodRecord;
import org.dromara.rpm.domain.bo.RpmProjectPeriodEquipmentLineBo;
import org.dromara.rpm.domain.bo.RpmProjectPeriodPersonnelLineBo;
import org.dromara.rpm.domain.bo.RpmProjectPeriodRecordBo;
import org.dromara.rpm.domain.bo.RpmProjectTimesheetQueryBo;
import org.dromara.rpm.domain.vo.RpmProjectPeriodEquipmentVo;
import org.dromara.rpm.domain.vo.RpmProjectPeriodPersonnelVo;
import org.dromara.rpm.domain.vo.RpmProjectPeriodRecordVo;
import org.dromara.rpm.domain.vo.RpmProjectTimesheetReportVo;
import org.dromara.rpm.domain.vo.RpmProjectTimesheetRowVo;
import org.dromara.rpm.domain.vo.RpmProjectVo;
import org.dromara.rpm.mapper.RpmBudgetExecutionMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectPeriodEquipmentMapper;
import org.dromara.rpm.mapper.RpmProjectPeriodPersonnelMapper;
import org.dromara.rpm.mapper.RpmProjectPeriodRecordMapper;
import org.dromara.rpm.service.IRpmProjectPeriodRecordService;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.support.RpmPeriodRecordErrorMessages;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 项目月度/阶段填报
 */
@RequiredArgsConstructor
@Service
@DS("slave")
public class RpmProjectPeriodRecordServiceImpl implements IRpmProjectPeriodRecordService {

    private static final String MODE_MONTHLY = "MONTHLY";
    private static final String MODE_PHASE = "PHASE";
    private static final int TIMESHEET_EXPORT_MAX_ROWS = 5000;

    private final RpmProjectPeriodRecordMapper recordMapper;
    private final RpmProjectPeriodPersonnelMapper personnelMapper;
    private final RpmProjectPeriodEquipmentMapper equipmentMapper;
    private final RpmBudgetExecutionMapper budgetExecutionMapper;
    private final RpmProjectMapper projectMapper;
    private final IRpmProjectService projectService;

    @Override
    public TableDataInfo<RpmProjectPeriodRecordVo> queryPageList(RpmProjectPeriodRecordBo bo, PageQuery pageQuery) {
        List<Long> scopeIds = null;
        if (bo.getProjectId() != null) {
            projectService.ensureNotCompleted(bo.getProjectId());
        } else {
            scopeIds = projectService.listProjectIdsForOngoingBusinessRead();
        }
        LambdaQueryWrapper<RpmProjectPeriodRecord> lqw = Wrappers.<RpmProjectPeriodRecord>lambdaQuery();
        if (bo.getProjectId() != null) {
            lqw.eq(RpmProjectPeriodRecord::getProjectId, bo.getProjectId());
        } else if (scopeIds != null) {
            if (scopeIds.isEmpty()) {
                lqw.apply("1 = 0");
            } else {
                lqw.in(RpmProjectPeriodRecord::getProjectId, scopeIds);
            }
        }
        lqw.orderByDesc(RpmProjectPeriodRecord::getReportDate)
            .orderByDesc(RpmProjectPeriodRecord::getCreateTime)
            .orderByDesc(RpmProjectPeriodRecord::getRecordId);
        Page<RpmProjectPeriodRecordVo> page = recordMapper.selectVoPage(pageQuery.build(), lqw);
        fillProjectInfo(page.getRecords());
        return TableDataInfo.build(page);
    }

    @Override
    public RpmProjectPeriodRecordVo queryById(Long recordId) {
        RpmProjectPeriodRecord entity = mustGet(recordId);
        projectService.ensureNotCompleted(entity.getProjectId());
        RpmProjectPeriodRecordVo vo = periodRecordToVo(entity);
        fillProjectInfo(List.of(vo));
        vo.setPersonnelLines(listPersonnelLines(recordId));
        vo.setEquipmentLines(listEquipmentLines(recordId));
        return vo;
    }

    private void fillProjectInfo(List<RpmProjectPeriodRecordVo> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        List<Long> ids = rows.stream().map(RpmProjectPeriodRecordVo::getProjectId).distinct().toList();
        List<RpmProjectVo> projects = projectMapper.selectVoByIds(ids);
        Map<Long, RpmProjectVo> map = projects.stream().collect(Collectors.toMap(RpmProjectVo::getProjectId, v -> v, (a, b) -> a));
        for (RpmProjectPeriodRecordVo vo : rows) {
            RpmProjectVo p = map.get(vo.getProjectId());
            if (p != null) {
                vo.setProjectName(p.getProjectName());
                vo.setProjectNo(p.getProjectNo());
            }
        }
    }

    @Override
    public Boolean insertByBo(RpmProjectPeriodRecordBo bo) {
        projectService.ensureInProgressOrCompleted(bo.getProjectId());
        projectService.ensureNotCompleted(bo.getProjectId());
        RpmProjectPeriodRecord add = periodRecordFromBo(bo);
        validBeforeSave(add, null);
        return recordMapper.insert(add) > 0;
    }

    @Override
    public Boolean updateByBo(RpmProjectPeriodRecordBo bo) {
        RpmProjectPeriodRecord exist = mustGet(bo.getRecordId());
        projectService.ensureInProgressOrCompleted(exist.getProjectId());
        projectService.ensureNotCompleted(exist.getProjectId());
        RpmProjectPeriodRecord update = periodRecordFromBo(bo);
        update.setProjectId(exist.getProjectId());
        validBeforeSave(update, bo.getRecordId());
        return recordMapper.updateById(update) > 0;
    }

    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, boolean isValid) {
        if (isValid) {
            List<RpmProjectPeriodRecord> list = recordMapper.selectByIds(ids);
            if (list.size() != ids.size()) {
                throw RpmPeriodRecordErrorMessages.deletePartialMissing();
            }
            for (RpmProjectPeriodRecord entity : list) {
                projectService.ensureInProgressOrCompleted(entity.getProjectId());
                projectService.ensureNotCompleted(entity.getProjectId());
            }
        }
        boolean deleted = recordMapper.deleteByIds(ids) > 0;
        if (deleted) {
            for (Long recordId : ids) {
                deleteLinesByRecordId(recordId);
            }
        }
        return deleted;
    }

    @Override
    public List<RpmProjectPeriodPersonnelVo> listPersonnelLines(Long recordId) {
        RpmProjectPeriodRecord entity = mustGet(recordId);
        projectService.ensureNotCompleted(entity.getProjectId());
        LambdaQueryWrapper<RpmProjectPeriodPersonnel> lqw = Wrappers.<RpmProjectPeriodPersonnel>lambdaQuery()
            .eq(RpmProjectPeriodPersonnel::getRecordId, recordId)
            .orderByAsc(RpmProjectPeriodPersonnel::getSortOrder)
            .orderByAsc(RpmProjectPeriodPersonnel::getLineId);
        return personnelMapper.selectVoList(lqw);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean savePersonnelLines(Long recordId, List<RpmProjectPeriodPersonnelLineBo> lines) {
        RpmProjectPeriodRecord entity = mustGetWritable(recordId);
        List<RpmProjectPeriodPersonnelLineBo> safeLines = lines == null ? List.of() : lines;
        List<RpmProjectPeriodPersonnel> toInsert = new ArrayList<>();
        int sort = 0;
        for (RpmProjectPeriodPersonnelLineBo line : safeLines) {
            validPersonnelLine(line);
            RpmProjectPeriodPersonnel row = new RpmProjectPeriodPersonnel();
            row.setRecordId(recordId);
            row.setProjectId(entity.getProjectId());
            row.setPersonName(StringUtils.trim(line.getPersonName()));
            row.setRoleTitle(StringUtils.trim(line.getRoleTitle()));
            row.setWorkHours(line.getWorkHours());
            row.setWorkContent(StringUtils.trim(line.getWorkContent()));
            row.setSortOrder(line.getSortOrder() != null ? line.getSortOrder() : sort++);
            toInsert.add(row);
        }
        personnelMapper.delete(Wrappers.<RpmProjectPeriodPersonnel>lambdaQuery()
            .eq(RpmProjectPeriodPersonnel::getRecordId, recordId));
        for (RpmProjectPeriodPersonnel row : toInsert) {
            personnelMapper.insert(row);
        }
        return true;
    }

    @Override
    public List<RpmProjectPeriodEquipmentVo> listEquipmentLines(Long recordId) {
        RpmProjectPeriodRecord entity = mustGet(recordId);
        projectService.ensureNotCompleted(entity.getProjectId());
        LambdaQueryWrapper<RpmProjectPeriodEquipment> lqw = Wrappers.<RpmProjectPeriodEquipment>lambdaQuery()
            .eq(RpmProjectPeriodEquipment::getRecordId, recordId)
            .orderByAsc(RpmProjectPeriodEquipment::getSortOrder)
            .orderByAsc(RpmProjectPeriodEquipment::getLineId);
        return equipmentMapper.selectVoList(lqw);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean saveEquipmentLines(Long recordId, List<RpmProjectPeriodEquipmentLineBo> lines) {
        RpmProjectPeriodRecord entity = mustGetWritable(recordId);
        List<RpmProjectPeriodEquipmentLineBo> safeLines = lines == null ? List.of() : lines;
        List<RpmProjectPeriodEquipment> toInsert = new ArrayList<>();
        int sort = 0;
        for (RpmProjectPeriodEquipmentLineBo line : safeLines) {
            validEquipmentLine(line);
            RpmProjectPeriodEquipment row = new RpmProjectPeriodEquipment();
            row.setRecordId(recordId);
            row.setProjectId(entity.getProjectId());
            row.setEquipmentName(StringUtils.trim(line.getEquipmentName()));
            row.setUsageHours(line.getUsageHours());
            row.setUsageDesc(StringUtils.trim(line.getUsageDesc()));
            row.setSortOrder(line.getSortOrder() != null ? line.getSortOrder() : sort++);
            toInsert.add(row);
        }
        equipmentMapper.delete(Wrappers.<RpmProjectPeriodEquipment>lambdaQuery()
            .eq(RpmProjectPeriodEquipment::getRecordId, recordId));
        for (RpmProjectPeriodEquipment row : toInsert) {
            equipmentMapper.insert(row);
        }
        return true;
    }

    @Override
    public RpmProjectTimesheetReportVo queryTimesheetReport(RpmProjectTimesheetQueryBo bo, PageQuery pageQuery) {
        List<RpmProjectTimesheetRowVo> allRows = buildTimesheetRows(bo);
        RpmProjectTimesheetReportVo report = summarizeTimesheetRows(allRows);
        long pageNum = pageQuery.getPageNum() == null || pageQuery.getPageNum() < 1 ? 1 : pageQuery.getPageNum();
        long pageSize = pageQuery.getPageSize() == null || pageQuery.getPageSize() < 1 ? 10 : pageQuery.getPageSize();
        int from = (int) Math.min((pageNum - 1) * pageSize, allRows.size());
        int to = (int) Math.min(from + pageSize, allRows.size());
        report.setRows(allRows.subList(from, to));
        report.setTotal(allRows.size());
        return report;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long generateStageReport(Long projectId, String phaseName, String bizYearMonth) {
        projectService.ensureInProgressOrCompleted(projectId);
        projectService.ensureNotCompleted(projectId);
        if (StringUtils.isBlank(bizYearMonth) || !bizYearMonth.trim().matches("\\d{4}-(0[1-9]|1[0-2])")) {
            throw RpmPeriodRecordErrorMessages.generateYearMonthInvalid();
        }
        String ym = bizYearMonth.trim();
        String phase = StringUtils.trim(phaseName);
        if (StringUtils.isBlank(phase)) {
            throw RpmPeriodRecordErrorMessages.phaseNameRequired();
        }

        List<RpmProjectPeriodRecord> monthlyRecords = recordMapper.selectList(
            Wrappers.<RpmProjectPeriodRecord>lambdaQuery()
                .eq(RpmProjectPeriodRecord::getProjectId, projectId)
                .eq(RpmProjectPeriodRecord::getRecordMode, MODE_MONTHLY)
                .eq(RpmProjectPeriodRecord::getBizYearMonth, ym)
                .orderByAsc(RpmProjectPeriodRecord::getRecordId));
        if (monthlyRecords.isEmpty()) {
            throw RpmPeriodRecordErrorMessages.generateNoMonthly();
        }

        YearMonth yearMonth = YearMonth.parse(ym);
        LocalDate monthStart = yearMonth.atDay(1);
        LocalDate monthEnd = yearMonth.atEndOfMonth();
        Date occurBegin = Date.from(monthStart.atStartOfDay(ZoneId.systemDefault()).toInstant());
        Date occurEnd = Date.from(monthEnd.atTime(23, 59, 59).atZone(ZoneId.systemDefault()).toInstant());

        List<RpmBudgetExecution> executions = budgetExecutionMapper.selectList(
            Wrappers.<RpmBudgetExecution>lambdaQuery()
                .eq(RpmBudgetExecution::getProjectId, projectId)
                .ge(RpmBudgetExecution::getOccurDate, occurBegin)
                .le(RpmBudgetExecution::getOccurDate, occurEnd));

        StringBuilder progress = new StringBuilder();
        progress.append("【阶段报告自动生成】归属 ").append(ym).append("，阶段：").append(phase).append('\n');
        for (int i = 0; i < monthlyRecords.size(); i++) {
            RpmProjectPeriodRecord mr = monthlyRecords.get(i);
            if (StringUtils.isNotBlank(mr.getProgressSummary())) {
                progress.append("--- 月度填报 ").append(i + 1).append(" ---\n")
                    .append(mr.getProgressSummary().trim()).append('\n');
            }
        }
        BigDecimal execTotal = executions.stream()
            .map(RpmBudgetExecution::getAmount)
            .filter(a -> a != null)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        progress.append("--- 经费执行（").append(ym).append("）---\n")
            .append("笔数：").append(executions.size())
            .append("，合计金额：").append(execTotal).append(" 元\n");

        StringBuilder equipment = new StringBuilder();
        StringBuilder personnel = new StringBuilder();
        for (RpmProjectPeriodRecord mr : monthlyRecords) {
            if (StringUtils.isNotBlank(mr.getEquipmentUsage())) {
                equipment.append(mr.getEquipmentUsage().trim()).append('\n');
            }
            if (StringUtils.isNotBlank(mr.getPersonnelNote())) {
                personnel.append(mr.getPersonnelNote().trim()).append('\n');
            }
        }

        RpmProjectPeriodRecord phaseRecord = new RpmProjectPeriodRecord();
        phaseRecord.setProjectId(projectId);
        phaseRecord.setRecordMode(MODE_PHASE);
        phaseRecord.setBizYearMonth(ym);
        phaseRecord.setPhaseName(phase);
        phaseRecord.setReportDate(new java.util.Date());
        phaseRecord.setProgressSummary(progress.toString().trim());
        phaseRecord.setEquipmentUsage(equipment.length() > 0 ? equipment.toString().trim() : null);
        phaseRecord.setPersonnelNote(personnel.length() > 0 ? personnel.toString().trim() : null);
        phaseRecord.setRemark("由 " + ym + " 月度填报与经费执行自动汇总生成");
        validBeforeSave(phaseRecord, null);
        recordMapper.insert(phaseRecord);

        Long phaseRecordId = phaseRecord.getRecordId();
        int personnelSort = 0;
        int equipmentSort = 0;
        for (RpmProjectPeriodRecord mr : monthlyRecords) {
            List<RpmProjectPeriodPersonnel> personnelRows = personnelMapper.selectList(
                Wrappers.<RpmProjectPeriodPersonnel>lambdaQuery()
                    .eq(RpmProjectPeriodPersonnel::getRecordId, mr.getRecordId())
                    .orderByAsc(RpmProjectPeriodPersonnel::getSortOrder));
            for (RpmProjectPeriodPersonnel src : personnelRows) {
                RpmProjectPeriodPersonnel row = new RpmProjectPeriodPersonnel();
                row.setRecordId(phaseRecordId);
                row.setProjectId(projectId);
                row.setPersonName(src.getPersonName());
                row.setRoleTitle(src.getRoleTitle());
                row.setWorkHours(src.getWorkHours());
                row.setWorkContent(src.getWorkContent());
                row.setSortOrder(personnelSort++);
                personnelMapper.insert(row);
            }
            List<RpmProjectPeriodEquipment> equipmentRows = equipmentMapper.selectList(
                Wrappers.<RpmProjectPeriodEquipment>lambdaQuery()
                    .eq(RpmProjectPeriodEquipment::getRecordId, mr.getRecordId())
                    .orderByAsc(RpmProjectPeriodEquipment::getSortOrder));
            for (RpmProjectPeriodEquipment src : equipmentRows) {
                RpmProjectPeriodEquipment row = new RpmProjectPeriodEquipment();
                row.setRecordId(phaseRecordId);
                row.setProjectId(projectId);
                row.setEquipmentName(src.getEquipmentName());
                row.setUsageHours(src.getUsageHours());
                row.setUsageDesc(src.getUsageDesc());
                row.setSortOrder(equipmentSort++);
                equipmentMapper.insert(row);
            }
        }
        return phaseRecordId;
    }

    @Override
    public List<RpmProjectTimesheetRowVo> listTimesheetExportRows(RpmProjectTimesheetQueryBo bo) {
        List<RpmProjectTimesheetRowVo> rows = buildTimesheetRows(bo);
        if (rows.size() > TIMESHEET_EXPORT_MAX_ROWS) {
            return rows.subList(0, TIMESHEET_EXPORT_MAX_ROWS);
        }
        return rows;
    }

    private List<RpmProjectTimesheetRowVo> buildTimesheetRows(RpmProjectTimesheetQueryBo bo) {
        RpmProjectTimesheetQueryBo query = bo == null ? new RpmProjectTimesheetQueryBo() : bo;
        List<Long> scopeIds = resolveTimesheetScopeProjectIds(query.getProjectId());
        if (scopeIds != null && scopeIds.isEmpty()) {
            return List.of();
        }
        LambdaQueryWrapper<RpmProjectPeriodRecord> recordQuery = Wrappers.<RpmProjectPeriodRecord>lambdaQuery();
        if (query.getProjectId() != null) {
            recordQuery.eq(RpmProjectPeriodRecord::getProjectId, query.getProjectId());
        } else if (scopeIds != null) {
            recordQuery.in(RpmProjectPeriodRecord::getProjectId, scopeIds);
        }
        if (StringUtils.isNotBlank(query.getBizYearMonthBegin())) {
            recordQuery.ge(RpmProjectPeriodRecord::getBizYearMonth, query.getBizYearMonthBegin().trim());
        }
        if (StringUtils.isNotBlank(query.getBizYearMonthEnd())) {
            recordQuery.le(RpmProjectPeriodRecord::getBizYearMonth, query.getBizYearMonthEnd().trim());
        }
        List<RpmProjectPeriodRecord> records = recordMapper.selectList(recordQuery);
        if (records.isEmpty()) {
            return List.of();
        }
        Map<Long, RpmProjectPeriodRecord> recordMap = records.stream()
            .collect(Collectors.toMap(RpmProjectPeriodRecord::getRecordId, r -> r, (a, b) -> a));
        List<Long> recordIds = records.stream().map(RpmProjectPeriodRecord::getRecordId).toList();
        LambdaQueryWrapper<RpmProjectPeriodPersonnel> personnelQuery = Wrappers.<RpmProjectPeriodPersonnel>lambdaQuery()
            .in(RpmProjectPeriodPersonnel::getRecordId, recordIds)
            .orderByAsc(RpmProjectPeriodPersonnel::getSortOrder)
            .orderByAsc(RpmProjectPeriodPersonnel::getLineId);
        if (StringUtils.isNotBlank(query.getPersonName())) {
            personnelQuery.like(RpmProjectPeriodPersonnel::getPersonName, query.getPersonName().trim());
        }
        List<RpmProjectPeriodPersonnel> personnelRows = personnelMapper.selectList(personnelQuery);
        if (personnelRows.isEmpty()) {
            return List.of();
        }
        List<Long> projectIds = personnelRows.stream().map(RpmProjectPeriodPersonnel::getProjectId).distinct().toList();
        Map<Long, RpmProjectVo> projectMap = projectMapper.selectVoByIds(projectIds).stream()
            .collect(Collectors.toMap(RpmProjectVo::getProjectId, p -> p, (a, b) -> a));
        List<RpmProjectTimesheetRowVo> rows = new ArrayList<>();
        for (RpmProjectPeriodPersonnel line : personnelRows) {
            RpmProjectPeriodRecord record = recordMap.get(line.getRecordId());
            if (record == null) {
                continue;
            }
            RpmProjectTimesheetRowVo row = new RpmProjectTimesheetRowVo();
            row.setLineId(line.getLineId());
            row.setRecordId(line.getRecordId());
            row.setProjectId(line.getProjectId());
            RpmProjectVo project = projectMap.get(line.getProjectId());
            if (project != null) {
                row.setProjectNo(project.getProjectNo());
                row.setProjectName(project.getProjectName());
            }
            row.setRecordModeLabel(recordModeLabel(record.getRecordMode()));
            row.setBizYearMonth(record.getBizYearMonth());
            row.setPhaseName(record.getPhaseName());
            row.setPersonName(line.getPersonName());
            row.setRoleTitle(line.getRoleTitle());
            row.setWorkHours(line.getWorkHours());
            row.setWorkContent(line.getWorkContent());
            rows.add(row);
        }
        rows.sort(Comparator
            .comparing(RpmProjectTimesheetRowVo::getBizYearMonth, Comparator.nullsLast(Comparator.reverseOrder()))
            .thenComparing(RpmProjectTimesheetRowVo::getProjectNo, Comparator.nullsLast(String::compareTo))
            .thenComparing(RpmProjectTimesheetRowVo::getPersonName, Comparator.nullsLast(String::compareTo)));
        return rows;
    }

    private RpmProjectTimesheetReportVo summarizeTimesheetRows(List<RpmProjectTimesheetRowVo> rows) {
        RpmProjectTimesheetReportVo report = new RpmProjectTimesheetReportVo();
        BigDecimal totalHours = BigDecimal.ZERO;
        Set<String> persons = new HashSet<>();
        for (RpmProjectTimesheetRowVo row : rows) {
            if (row.getWorkHours() != null) {
                totalHours = totalHours.add(row.getWorkHours());
            }
            if (StringUtils.isNotBlank(row.getPersonName())) {
                persons.add(row.getPersonName().trim());
            }
        }
        report.setTotalWorkHours(totalHours);
        report.setDistinctPersonCount(persons.size());
        report.setTotal(rows.size());
        return report;
    }

    private List<Long> resolveTimesheetScopeProjectIds(Long projectId) {
        if (projectId != null) {
            projectService.ensureNotCompleted(projectId);
            return null;
        }
        return projectService.listProjectIdsForOngoingBusinessRead();
    }

    private static String recordModeLabel(String recordMode) {
        if (MODE_MONTHLY.equals(recordMode)) {
            return "月度填报";
        }
        if (MODE_PHASE.equals(recordMode)) {
            return "阶段填报";
        }
        return recordMode;
    }

    private RpmProjectPeriodRecord mustGetWritable(Long recordId) {
        RpmProjectPeriodRecord entity = mustGet(recordId);
        projectService.ensureInProgressOrCompleted(entity.getProjectId());
        projectService.ensureNotCompleted(entity.getProjectId());
        return entity;
    }

    private void deleteLinesByRecordId(Long recordId) {
        personnelMapper.delete(Wrappers.<RpmProjectPeriodPersonnel>lambdaQuery()
            .eq(RpmProjectPeriodPersonnel::getRecordId, recordId));
        equipmentMapper.delete(Wrappers.<RpmProjectPeriodEquipment>lambdaQuery()
            .eq(RpmProjectPeriodEquipment::getRecordId, recordId));
    }

    private static void validPersonnelLine(RpmProjectPeriodPersonnelLineBo line) {
        if (line == null || StringUtils.isBlank(line.getPersonName())) {
            throw RpmPeriodRecordErrorMessages.personNameRequired();
        }
        if (line.getWorkHours() == null || line.getWorkHours().compareTo(BigDecimal.ZERO) <= 0) {
            throw RpmPeriodRecordErrorMessages.workHoursInvalid();
        }
    }

    private static void validEquipmentLine(RpmProjectPeriodEquipmentLineBo line) {
        if (line == null || StringUtils.isBlank(line.getEquipmentName())) {
            throw RpmPeriodRecordErrorMessages.equipmentNameRequired();
        }
        if (line.getUsageHours() != null && line.getUsageHours().compareTo(BigDecimal.ZERO) <= 0) {
            throw RpmPeriodRecordErrorMessages.usageHoursInvalid();
        }
    }

    private static RpmProjectPeriodRecord periodRecordFromBo(RpmProjectPeriodRecordBo bo) {
        RpmProjectPeriodRecord e = new RpmProjectPeriodRecord();
        e.setRecordId(bo.getRecordId());
        e.setProjectId(bo.getProjectId());
        e.setRecordMode(bo.getRecordMode());
        e.setBizYearMonth(bo.getBizYearMonth());
        e.setPhaseName(bo.getPhaseName());
        e.setReportDate(bo.getReportDate());
        e.setProgressSummary(bo.getProgressSummary());
        e.setEquipmentUsage(bo.getEquipmentUsage());
        e.setPersonnelNote(bo.getPersonnelNote());
        e.setRemark(bo.getRemark());
        e.setCreateDept(bo.getCreateDept());
        e.setCreateBy(bo.getCreateBy());
        e.setCreateTime(bo.getCreateTime());
        e.setUpdateBy(bo.getUpdateBy());
        e.setUpdateTime(bo.getUpdateTime());
        return e;
    }

    private static RpmProjectPeriodRecordVo periodRecordToVo(RpmProjectPeriodRecord entity) {
        RpmProjectPeriodRecordVo vo = new RpmProjectPeriodRecordVo();
        vo.setRecordId(entity.getRecordId());
        vo.setProjectId(entity.getProjectId());
        vo.setRecordMode(entity.getRecordMode());
        vo.setBizYearMonth(entity.getBizYearMonth());
        vo.setPhaseName(entity.getPhaseName());
        vo.setReportDate(entity.getReportDate());
        vo.setProgressSummary(entity.getProgressSummary());
        vo.setEquipmentUsage(entity.getEquipmentUsage());
        vo.setPersonnelNote(entity.getPersonnelNote());
        vo.setRemark(entity.getRemark());
        vo.setCreateTime(entity.getCreateTime());
        vo.setUpdateTime(entity.getUpdateTime());
        return vo;
    }

    private RpmProjectPeriodRecord mustGet(Long recordId) {
        RpmProjectPeriodRecord entity = recordMapper.selectById(recordId);
        if (entity == null) {
            throw RpmPeriodRecordErrorMessages.notFound();
        }
        return entity;
    }

    private void validBeforeSave(RpmProjectPeriodRecord entity, Long excludeRecordId) {
        if (MODE_MONTHLY.equals(entity.getRecordMode())) {
            if (StringUtils.isBlank(entity.getBizYearMonth())) {
                throw RpmPeriodRecordErrorMessages.monthlyYearMonthRequired();
            }
            if (!entity.getBizYearMonth().matches("\\d{4}-(0[1-9]|1[0-2])")) {
                throw RpmPeriodRecordErrorMessages.monthlyYearMonthFormatInvalid();
            }
        } else if (MODE_PHASE.equals(entity.getRecordMode())) {
            if (StringUtils.isBlank(entity.getPhaseName())) {
                throw RpmPeriodRecordErrorMessages.phaseNameRequired();
            }
        } else {
            throw RpmPeriodRecordErrorMessages.recordModeInvalid();
        }

        if (MODE_MONTHLY.equals(entity.getRecordMode())) {
            LambdaQueryWrapper<RpmProjectPeriodRecord> q = Wrappers.<RpmProjectPeriodRecord>lambdaQuery()
                .eq(RpmProjectPeriodRecord::getProjectId, entity.getProjectId())
                .eq(RpmProjectPeriodRecord::getRecordMode, MODE_MONTHLY)
                .eq(RpmProjectPeriodRecord::getBizYearMonth, entity.getBizYearMonth());
            if (excludeRecordId != null) {
                q.ne(RpmProjectPeriodRecord::getRecordId, excludeRecordId);
            }
            if (recordMapper.selectCount(q) > 0) {
                throw RpmPeriodRecordErrorMessages.monthlyDuplicate();
            }
        }
    }
}
