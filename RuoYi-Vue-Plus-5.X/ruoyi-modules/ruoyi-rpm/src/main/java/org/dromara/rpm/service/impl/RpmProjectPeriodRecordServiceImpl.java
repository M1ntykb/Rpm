package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.RpmProjectPeriodRecord;
import org.dromara.rpm.domain.bo.RpmProjectPeriodRecordBo;
import org.dromara.rpm.domain.vo.RpmProjectPeriodRecordVo;
import org.dromara.rpm.domain.vo.RpmProjectVo;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectPeriodRecordMapper;
import org.dromara.rpm.service.IRpmProjectPeriodRecordService;
import org.dromara.rpm.service.IRpmProjectService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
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
                throw new ServiceException("记录不存在或已删除");
            }
            for (RpmProjectPeriodRecord entity : list) {
                projectService.ensureInProgressOrCompleted(entity.getProjectId());
                projectService.ensureNotCompleted(entity.getProjectId());
            }
        }
        return recordMapper.deleteByIds(ids) > 0;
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
            throw new ServiceException("填报记录不存在");
        }
        return entity;
    }

    private void validBeforeSave(RpmProjectPeriodRecord entity, Long excludeRecordId) {
        if (MODE_MONTHLY.equals(entity.getRecordMode())) {
            if (StringUtils.isBlank(entity.getBizYearMonth())) {
                throw new ServiceException("月度填报须填写归属年月（YYYY-MM）");
            }
            if (!entity.getBizYearMonth().matches("\\d{4}-(0[1-9]|1[0-2])")) {
                throw new ServiceException("年月格式须为 YYYY-MM");
            }
        } else if (MODE_PHASE.equals(entity.getRecordMode())) {
            if (StringUtils.isBlank(entity.getPhaseName())) {
                throw new ServiceException("阶段填报须填写阶段名称");
            }
        } else {
            throw new ServiceException("填报类型无效，仅支持 MONTHLY 或 PHASE");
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
                throw new ServiceException("该项目该自然月已存在月度填报");
            }
        }
    }
}
