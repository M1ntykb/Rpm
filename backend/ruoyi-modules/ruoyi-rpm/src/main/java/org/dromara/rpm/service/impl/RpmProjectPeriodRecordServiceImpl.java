package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.RpmBudgetExecution;
import org.dromara.rpm.domain.RpmAchievement;
import org.dromara.rpm.domain.RpmProjectMilestone;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectPeriodEquipment;
import org.dromara.rpm.domain.RpmProjectPeriodPersonnel;
import org.dromara.rpm.domain.RpmProjectPeriodRecord;
import org.dromara.rpm.domain.bo.RpmProjectPeriodEquipmentLineBo;
import org.dromara.rpm.domain.bo.RpmProjectPeriodPersonnelLineBo;
import org.dromara.rpm.domain.bo.RpmProjectPeriodRecordBo;
import org.dromara.rpm.domain.bo.RpmProjectReportPreviewBo;
import org.dromara.rpm.domain.vo.RpmProjectPeriodEquipmentVo;
import org.dromara.rpm.domain.vo.RpmProjectPeriodPersonnelVo;
import org.dromara.rpm.domain.vo.RpmProjectPeriodRecordVo;
import org.dromara.rpm.domain.vo.RpmProjectVo;
import org.dromara.rpm.mapper.RpmBudgetExecutionMapper;
import org.dromara.rpm.mapper.RpmAchievementMapper;
import org.dromara.rpm.mapper.RpmProjectMilestoneMapper;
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
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Objects;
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

    private final RpmProjectPeriodRecordMapper recordMapper;
    private final RpmProjectPeriodPersonnelMapper personnelMapper;
    private final RpmProjectPeriodEquipmentMapper equipmentMapper;
    private final RpmBudgetExecutionMapper budgetExecutionMapper;
    private final RpmProjectMapper projectMapper;
    private final IRpmProjectService projectService;
    private final RpmAchievementMapper achievementMapper;
    private final RpmProjectMilestoneMapper milestoneMapper;
    private final ObjectMapper objectMapper;

    @Override
    public TableDataInfo<RpmProjectPeriodRecordVo> queryPageList(RpmProjectPeriodRecordBo bo, PageQuery pageQuery) {
        List<Long> scopeIds = null;
        if (bo.getProjectId() != null) {
            projectService.ensureProjectAffiliated(bo.getProjectId());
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
        projectService.ensureProjectAffiliated(entity.getProjectId());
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
        projectService.ensureProjectWriteAffiliated(bo.getProjectId());
        projectService.ensureInProgressOrCompleted(bo.getProjectId());
        projectService.ensureNotCompleted(bo.getProjectId());
        RpmProjectPeriodRecord add = periodRecordFromBo(bo);
        prepareSourceSnapshot(add, null);
        validBeforeSave(add, null);
        return recordMapper.insert(add) > 0;
    }

    @Override
    public Boolean updateByBo(RpmProjectPeriodRecordBo bo) {
        RpmProjectPeriodRecord exist = mustGet(bo.getRecordId());
        projectService.ensureProjectWriteAffiliated(exist.getProjectId());
        projectService.ensureInProgressOrCompleted(exist.getProjectId());
        projectService.ensureNotCompleted(exist.getProjectId());
        RpmProjectPeriodRecord update = periodRecordFromBo(bo);
        update.setProjectId(exist.getProjectId());
        prepareSourceSnapshot(update, exist);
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
                projectService.ensureProjectWriteAffiliated(entity.getProjectId());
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
        projectService.ensureProjectAffiliated(entity.getProjectId());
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
        projectService.ensureProjectAffiliated(entity.getProjectId());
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
    @Transactional(rollbackFor = Exception.class)
    public Long generateStageReport(Long projectId, String phaseName, String bizYearMonth) {
        projectService.ensureProjectWriteAffiliated(projectId);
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
    public RpmProjectPeriodRecordVo previewReport(RpmProjectReportPreviewBo bo) {
        projectService.ensureProjectAffiliated(bo.getProjectId());
        projectService.ensureInProgress(bo.getProjectId());
        YearMonth from = parseReportMonth(bo.getReportFrom());
        YearMonth to = parseReportMonth(bo.getReportTo());
        if (from.isAfter(to)) {
            throw new ServiceException("报告开始月份不能晚于结束月份");
        }
        if (StringUtils.isBlank(bo.getPhaseName())) {
            throw RpmPeriodRecordErrorMessages.phaseNameRequired();
        }
        Date begin = Date.from(from.atDay(1).atStartOfDay(ZoneId.systemDefault()).toInstant());
        Date endExclusive = Date.from(to.plusMonths(1).atDay(1).atStartOfDay(ZoneId.systemDefault()).toInstant());
        List<RpmProjectPeriodRecord> monthly = recordMapper.selectList(Wrappers.<RpmProjectPeriodRecord>lambdaQuery()
            .eq(RpmProjectPeriodRecord::getProjectId, bo.getProjectId())
            .eq(RpmProjectPeriodRecord::getRecordMode, MODE_MONTHLY)
            .ge(RpmProjectPeriodRecord::getBizYearMonth, from.toString())
            .le(RpmProjectPeriodRecord::getBizYearMonth, to.toString())
            .orderByAsc(RpmProjectPeriodRecord::getBizYearMonth));
        List<RpmBudgetExecution> executions = budgetExecutionMapper.selectList(Wrappers.<RpmBudgetExecution>lambdaQuery()
            .eq(RpmBudgetExecution::getProjectId, bo.getProjectId())
            .ge(RpmBudgetExecution::getOccurDate, begin).lt(RpmBudgetExecution::getOccurDate, endExclusive)
            .orderByAsc(RpmBudgetExecution::getOccurDate).orderByAsc(RpmBudgetExecution::getExecutionId));
        List<RpmProjectMilestone> milestones = milestoneMapper.selectList(Wrappers.<RpmProjectMilestone>lambdaQuery()
            .eq(RpmProjectMilestone::getProjectId, bo.getProjectId())
            .eq(RpmProjectMilestone::getMilestoneStatus, "2")
            .ge(RpmProjectMilestone::getActualDate, begin).lt(RpmProjectMilestone::getActualDate, endExclusive)
            .orderByAsc(RpmProjectMilestone::getActualDate).orderByAsc(RpmProjectMilestone::getMilestoneId));
        List<RpmAchievement> achievements = achievementMapper.selectList(Wrappers.<RpmAchievement>lambdaQuery()
            .eq(RpmAchievement::getProjectId, bo.getProjectId())
            .ge(RpmAchievement::getPublishDate, begin).lt(RpmAchievement::getPublishDate, endExclusive)
            .orderByAsc(RpmAchievement::getPublishDate).orderByAsc(RpmAchievement::getAchievementId));

        BigDecimal total = executions.stream().map(RpmBudgetExecution::getAmount)
            .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        StringBuilder progress = new StringBuilder("【报告期】").append(from).append(" 至 ").append(to).append('\n');
        progress.append("【已登记月报】\n");
        if (monthly.isEmpty()) progress.append("报告期内暂无月报，请补充实际进展。\n");
        for (RpmProjectPeriodRecord row : monthly) {
            progress.append("[月报#").append(row.getRecordId()).append(" / ").append(row.getBizYearMonth()).append("] ")
                .append(StringUtils.blankToDefault(row.getProgressSummary(), "未填写进展")).append('\n');
        }
        progress.append("【已完成里程碑】\n");
        if (milestones.isEmpty()) progress.append("报告期内暂无已登记完成节点。\n");
        for (RpmProjectMilestone row : milestones) {
            progress.append("[里程碑#").append(row.getMilestoneId()).append("] ").append(row.getMilestoneName()).append('\n');
        }
        progress.append("【已登记成果】\n");
        if (achievements.isEmpty()) progress.append("报告期内暂无已登记成果。\n");
        for (RpmAchievement row : achievements) {
            progress.append("[成果#").append(row.getAchievementId()).append("] ").append(row.getAchvTitle()).append('\n');
        }
        progress.append("【经费执行】").append(executions.size()).append(" 笔，共 ").append(total.toPlainString()).append(" 元\n")
            .append("【问题、偏差及后续计划】请核对上述台账内容后补充。\n");
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("projectId", bo.getProjectId().toString());
        snapshot.put("reportFrom", from.toString());
        snapshot.put("reportTo", to.toString());
        snapshot.put("generatedAt", new Date());
        snapshot.put("monthlyRecords", monthly);
        snapshot.put("milestones", milestones);
        snapshot.put("achievements", achievements);
        snapshot.put("budgetExecutions", executions);
        snapshot.put("executionAmount", total);

        RpmProjectPeriodRecordVo result = new RpmProjectPeriodRecordVo();
        result.setProjectId(bo.getProjectId());
        result.setRecordMode(MODE_PHASE);
        result.setPhaseName(bo.getPhaseName().trim());
        result.setReportFrom(from.toString());
        result.setReportTo(to.toString());
        result.setReportDate(new Date());
        result.setProgressSummary(progress.toString());
        result.setPersonnelNote(monthly.stream().map(RpmProjectPeriodRecord::getPersonnelNote)
            .filter(StringUtils::isNotBlank).collect(Collectors.joining("\n")));
        result.setEquipmentUsage(monthly.stream().map(RpmProjectPeriodRecord::getEquipmentUsage)
            .filter(StringUtils::isNotBlank).collect(Collectors.joining("\n")));
        try {
            result.setSourceSnapshot(objectMapper.writeValueAsString(snapshot));
        } catch (JsonProcessingException ex) {
            throw new ServiceException("报告来源快照生成失败");
        }
        return result;
    }

    @Override
    public RpmProjectPeriodRecordVo reusePrevious(Long projectId, String bizYearMonth) {
        projectService.ensureProjectAffiliated(projectId);
        projectService.ensureInProgress(projectId);
        String month = parseReportMonth(bizYearMonth).toString();
        RpmProjectPeriodRecord previous = recordMapper.selectOne(Wrappers.<RpmProjectPeriodRecord>lambdaQuery()
            .eq(RpmProjectPeriodRecord::getProjectId, projectId)
            .eq(RpmProjectPeriodRecord::getRecordMode, MODE_MONTHLY)
            .lt(RpmProjectPeriodRecord::getBizYearMonth, month)
            .orderByDesc(RpmProjectPeriodRecord::getBizYearMonth).last("limit 1"));
        if (previous == null) {
            throw new ServiceException("没有可沿用的上一期月报");
        }
        RpmProjectPeriodRecordVo result = new RpmProjectPeriodRecordVo();
        result.setProjectId(projectId);
        result.setBizYearMonth(previous.getBizYearMonth());
        result.setProgressSummary(previous.getProgressSummary());
        List<RpmProjectPeriodPersonnelVo> personnel = listPersonnelLines(previous.getRecordId());
        for (RpmProjectPeriodPersonnelVo line : personnel) {
            line.setLineId(null);
            line.setRecordId(null);
            line.setWorkHours(null);
            line.setWorkContent(null);
        }
        List<RpmProjectPeriodEquipmentVo> equipment = listEquipmentLines(previous.getRecordId());
        for (RpmProjectPeriodEquipmentVo line : equipment) {
            line.setLineId(null);
            line.setRecordId(null);
            line.setUsageHours(null);
            line.setUsageDesc(null);
        }
        result.setPersonnelLines(personnel);
        result.setEquipmentLines(equipment);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveDraft(RpmProjectPeriodRecordBo bo) {
        projectService.ensureProjectWriteAffiliated(bo.getProjectId());
        projectService.ensureInProgress(bo.getProjectId());
        RpmProject lockedProject = projectMapper.selectByIdForUpdate(bo.getProjectId());
        if (lockedProject == null) {
            throw new ServiceException("项目不存在");
        }
        if (!"IN_PROGRESS".equals(lockedProject.getProjectStatus())) {
            throw new ServiceException("仅在研项目可以保存周期填报");
        }
        RpmProjectPeriodRecord record = periodRecordFromBo(bo);
        RpmProjectPeriodRecord existing = null;
        if (record.getRecordId() != null) {
            existing = mustGet(record.getRecordId());
            if (!Objects.equals(existing.getProjectId(), bo.getProjectId())) {
                throw new ServiceException("填报记录与当前项目不一致");
            }
        }
        prepareSourceSnapshot(record, existing);
        validBeforeSave(record, record.getRecordId());
        if (bo.getPersonnelLines() != null) bo.getPersonnelLines().forEach(RpmProjectPeriodRecordServiceImpl::validPersonnelLine);
        if (bo.getEquipmentLines() != null) bo.getEquipmentLines().forEach(RpmProjectPeriodRecordServiceImpl::validEquipmentLine);
        if (record.getRecordId() == null) {
            if (recordMapper.insert(record) != 1) throw new ServiceException("填报保存失败");
        } else if (recordMapper.updateById(record) != 1) {
            throw new ServiceException("填报保存失败，请刷新重试");
        }
        if (bo.getPersonnelLines() != null) savePersonnelLines(record.getRecordId(), bo.getPersonnelLines());
        if (bo.getEquipmentLines() != null) saveEquipmentLines(record.getRecordId(), bo.getEquipmentLines());
        return record.getRecordId();
    }

    /** 来源由服务端重查核验；已保存报告的来源固定，不随台账更新或编辑请求改写。 */
    private void prepareSourceSnapshot(RpmProjectPeriodRecord record, RpmProjectPeriodRecord existing) {
        if (existing != null && StringUtils.isNotBlank(existing.getSourceSnapshot())) {
            if ((record.getSourceSnapshot() != null && !record.getSourceSnapshot().equals(existing.getSourceSnapshot()))
                || (record.getReportFrom() != null && !record.getReportFrom().equals(existing.getReportFrom()))
                || (record.getReportTo() != null && !record.getReportTo().equals(existing.getReportTo()))
                || !MODE_PHASE.equals(record.getRecordMode())) {
                throw new ServiceException("已保存报告的来源与报告期已固定，需要新报告时请重新预填");
            }
            record.setSourceSnapshot(existing.getSourceSnapshot());
            record.setReportFrom(existing.getReportFrom());
            record.setReportTo(existing.getReportTo());
            return;
        }
        if (StringUtils.isBlank(record.getSourceSnapshot())) return;
        if (!MODE_PHASE.equals(record.getRecordMode())) {
            throw new ServiceException("报告来源快照仅适用于阶段报告");
        }
        RpmProjectReportPreviewBo request = new RpmProjectReportPreviewBo();
        request.setProjectId(record.getProjectId());
        request.setPhaseName(record.getPhaseName());
        request.setReportFrom(record.getReportFrom());
        request.setReportTo(record.getReportTo());
        String canonical = previewReport(request).getSourceSnapshot();
        try {
            JsonNode suppliedNode = objectMapper.readTree(record.getSourceSnapshot());
            JsonNode canonicalNode = objectMapper.readTree(canonical);
            if (!(suppliedNode instanceof ObjectNode supplied) || !(canonicalNode instanceof ObjectNode expected)) {
                throw new ServiceException("报告来源快照格式无效");
            }
            supplied.remove("generatedAt");
            expected.remove("generatedAt");
            if (!supplied.equals(expected)) {
                throw new ServiceException("报告来源台账已变化或来源不一致，请重新预填并核对后保存");
            }
            record.setSourceSnapshot(canonical);
        } catch (JsonProcessingException ex) {
            throw new ServiceException("报告来源快照格式无效");
        }
    }

    private static YearMonth parseReportMonth(String month) {
        if (month == null || !month.matches("\\d{4}-(0[1-9]|1[0-2])")) {
            throw new ServiceException("报告月份格式应为 YYYY-MM");
        }
        return YearMonth.parse(month);
    }

    private RpmProjectPeriodRecord mustGetWritable(Long recordId) {
        RpmProjectPeriodRecord entity = mustGet(recordId);
        projectService.ensureProjectWriteAffiliated(entity.getProjectId());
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
        e.setReportFrom(bo.getReportFrom());
        e.setReportTo(bo.getReportTo());
        e.setSourceSnapshot(bo.getSourceSnapshot());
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
        vo.setReportFrom(entity.getReportFrom());
        vo.setReportTo(entity.getReportTo());
        vo.setSourceSnapshot(entity.getSourceSnapshot());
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
        if (StringUtils.isNotBlank(entity.getReportFrom()) || StringUtils.isNotBlank(entity.getReportTo())) {
            if (parseReportMonth(entity.getReportFrom()).isAfter(parseReportMonth(entity.getReportTo()))) {
                throw new ServiceException("报告开始月份不能晚于结束月份");
            }
        }
        if (StringUtils.isNotBlank(entity.getSourceSnapshot())) {
            try {
                JsonNode snapshot = objectMapper.readTree(entity.getSourceSnapshot());
                if (!String.valueOf(entity.getProjectId()).equals(snapshot.path("projectId").asText())
                    || !Objects.equals(entity.getReportFrom(), snapshot.path("reportFrom").asText())
                    || !Objects.equals(entity.getReportTo(), snapshot.path("reportTo").asText())) {
                    throw new ServiceException("报告期或项目已改变，请重新预填报告");
                }
            } catch (JsonProcessingException ex) {
                throw new ServiceException("报告来源快照格式无效");
            }
        }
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
